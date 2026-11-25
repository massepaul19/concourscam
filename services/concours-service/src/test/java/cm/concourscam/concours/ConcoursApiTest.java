package cm.concourscam.concours;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Tests de l'API de concours-service sur une vraie base PostgreSQL jetable (Testcontainers).
 * La base contient les données de V2__donnees_test.sql : 8 établissements, 11 concours (3 brouillons).
 * Les données créées par les tests commencent par « Test » et sont effacées après chaque test.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class ConcoursApiTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> base = new PostgreSQLContainer<>("postgres:16");

    @Autowired MockMvc mvc;
    @Autowired JdbcClient db;

    private static final MediaType JSON = MediaType.APPLICATION_JSON;

    private static final String CAL = """
            {"ouvertureInscriptions":"2027-02-01T08:00:00+01:00","clotureInscriptions":"2027-04-30T17:00:00+01:00",\
            "debutEpreuves":"2027-06-14","finEpreuves":"2027-06-16","publicationResultats":"2027-07-15T10:00:00+01:00"}""";

    // ---------- outils ----------

    private static RequestPostProcessor agent() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_agent"));
    }

    private static RequestPostProcessor candidat() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_candidat"));
    }

    @AfterEach
    void nettoyer() {
        db.sql("DELETE FROM concours WHERE etablissement_id IN (SELECT id FROM etablissement WHERE nom LIKE 'Test %')").update();
        db.sql("DELETE FROM filiere WHERE etablissement_id IN (SELECT id FROM etablissement WHERE nom LIKE 'Test %')").update();
        db.sql("DELETE FROM etablissement WHERE nom LIKE 'Test %'").update();
    }

    private static String corps(ResultActions r) throws Exception {
        return r.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private String creerEtablissement(String nom) throws Exception {
        String rep = corps(mvc.perform(post("/api/etablissements").with(agent()).contentType(JSON)
                .content("{\"nom\":\"" + nom + "\",\"type\":\"AUTRE\",\"region\":\"CENTRE\",\"ville\":\"Yaounde\"}"))
                .andExpect(status().isCreated()));
        return JsonPath.read(rep, "$.id");
    }

    private String creerFiliere(String etablissementId, String code) throws Exception {
        String rep = corps(mvc.perform(post("/api/etablissements/" + etablissementId + "/filieres").with(agent())
                .contentType(JSON).content("{\"code\":\"" + code + "\",\"intitule\":\"Genie test\"}"))
                .andExpect(status().isCreated()));
        return JsonPath.read(rep, "$.id");
    }

    private static String concours(String etab, String intitule, String calendrier, String filieres) {
        return "{\"etablissementId\":\"" + etab + "\",\"intitule\":\"" + intitule + "\",\"session\":\"2027\","
                + "\"fraisInscription\":25000,\"calendrier\":" + calendrier + ","
                + "\"regles\":[{\"type\":\"AGE\",\"ageMin\":17,\"ageMax\":25,\"dateReferenceAge\":\"2027-12-31\"},"
                + "{\"type\":\"SERIE_BAC\",\"seriesAcceptees\":[\"C\",\"D\"]}],"
                + "\"filieres\":[" + filieres + "]}";
    }

    private static String offerte(String filiereId, int places) {
        return "{\"filiereId\":\"" + filiereId + "\",\"nombrePlaces\":" + places + "}";
    }

    // ---------- lecture (publique) ----------

    @Test
    void lectureDesConcoursPublics() throws Exception {
        mvc.perform(get("/api/concours"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(8))
                .andExpect(jsonPath("$.content.length()").value(8));
    }

    @Test
    void filtresParStatut() throws Exception {
        mvc.perform(get("/api/concours").param("statut", "PUBLIE"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(4));
        mvc.perform(get("/api/concours").param("statut", "CLOTURE"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(4));
    }

    @Test
    void etablissementsEtFiltres() throws Exception {
        mvc.perform(get("/api/etablissements")).andExpect(jsonPath("$.totalElements").value(8));
        mvc.perform(get("/api/etablissements").param("region", "LITTORAL")).andExpect(jsonPath("$.totalElements").value(2));
        mvc.perform(get("/api/etablissements").param("q", "poly")).andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void detailDUnConcours() throws Exception {
        String liste = corps(mvc.perform(get("/api/concours").param("q", "informatique")).andExpect(status().isOk()));
        String id = JsonPath.read(liste, "$.content[0].id");
        mvc.perform(get("/api/concours/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("PUBLIE"))
                .andExpect(jsonPath("$.filieres[0].code").value("GIN"))
                .andExpect(jsonPath("$.regles.length()").value(2))
                .andExpect(jsonPath("$.calendrier.debutEpreuves").value("2027-02-20"));
    }

    @Test
    void erreursAuFormatDuContrat() throws Exception {
        mvc.perform(get("/api/concours/00000000-0000-0000-0000-000000000000"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("RESSOURCE_INTROUVABLE"));
        mvc.perform(get("/api/concours/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ECHEC"));
        mvc.perform(get("/api/concours").param("size", "500"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("size"));
    }

    @Test
    void brouillonsReservesAuxAgents() throws Exception {
        mvc.perform(get("/api/concours").param("statut", "BROUILLON")).andExpect(status().isForbidden());
        mvc.perform(get("/api/concours").param("statut", "BROUILLON").with(candidat())).andExpect(status().isForbidden());
        mvc.perform(get("/api/concours").param("statut", "BROUILLON").with(agent()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(3));
        mvc.perform(get("/api/concours").with(agent())).andExpect(jsonPath("$.totalElements").value(11));
        mvc.perform(get("/api/concours")).andExpect(jsonPath("$.totalElements").value(8));
    }

    // ---------- sécurité ----------

    @Test
    void ecritureSansJeton() throws Exception {
        mvc.perform(post("/api/etablissements").contentType(JSON)
                        .content("{\"nom\":\"Test X\",\"type\":\"AUTRE\",\"region\":\"CENTRE\",\"ville\":\"Yaounde\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", containsString("Bearer")))
                .andExpect(jsonPath("$.code").value("NON_AUTHENTIFIE"));
    }

    @Test
    void ecritureAvecRoleCandidat() throws Exception {
        mvc.perform(post("/api/etablissements").with(candidat()).contentType(JSON)
                        .content("{\"nom\":\"Test X\",\"type\":\"AUTRE\",\"region\":\"CENTRE\",\"ville\":\"Yaounde\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCES_REFUSE"));
    }

    @Test
    void jetonInvalide() throws Exception {
        mvc.perform(get("/api/concours").header("Authorization", "Bearer abc.def.ghi"))
                .andExpect(status().isUnauthorized());
    }

    // ---------- écriture (rôle agent) ----------

    @Test
    void creationEtablissementEtFiliere() throws Exception {
        mvc.perform(post("/api/etablissements").with(agent()).contentType(JSON)
                        .content("{\"nom\":\"Test Creation\",\"type\":\"AUTRE\",\"region\":\"CENTRE\",\"ville\":\"Yaounde\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/etablissements/")))
                .andExpect(jsonPath("$.nom").value("Test Creation"));
    }

    @Test
    void calendrierInvalideALaCreation() throws Exception {
        String etab = creerEtablissement("Test Ordre");
        String fil = creerFiliere(etab, "GIN");
        String ordreFaux = CAL.replace("2027-04-30T17", "2027-01-01T17");   // clôture avant l'ouverture
        mvc.perform(post("/api/concours").with(agent()).contentType(JSON)
                        .content(concours(etab, "Test Ordre", ordreFaux, offerte(fil, 10))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CALENDRIER_INVALIDE"));
    }

    @Test
    void filiereDUnAutreEtablissement() throws Exception {
        String a = creerEtablissement("Test Ecole A");
        String b = creerEtablissement("Test Ecole B");
        String filiereDeB = creerFiliere(b, "GIN");
        mvc.perform(post("/api/concours").with(agent()).contentType(JSON)
                        .content(concours(a, "Test Mauvaise filiere", CAL, offerte(filiereDeB, 10))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("FILIERE_INVALIDE"));
    }

    @Test
    void champsInvalidesEtEtablissementInconnu() throws Exception {
        String etab = creerEtablissement("Test Champs");
        mvc.perform(post("/api/concours").with(agent()).contentType(JSON)
                        .content(concours(etab, "ab", CAL, "")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ECHEC"))
                .andExpect(jsonPath("$.erreurs[?(@.champ=='intitule')]").exists());
        mvc.perform(post("/api/concours").with(agent()).contentType(JSON)
                        .content(concours("00000000-0000-0000-0000-000000000000", "Test Fantome", CAL, "")))
                .andExpect(status().isNotFound());
    }

    @Test
    void publicationSansFiliere() throws Exception {
        String etab = creerEtablissement("Test Vide");
        String cree = corps(mvc.perform(post("/api/concours").with(agent()).contentType(JSON)
                        .content(concours(etab, "Test Concours vide", CAL, "")))
                .andExpect(status().isCreated()));
        String id = JsonPath.read(cree, "$.id");
        mvc.perform(post("/api/concours/" + id + "/publication").with(agent()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONCOURS_INCOMPLET"));
    }

    @Test
    void cycleDeVieDUnConcours() throws Exception {
        String etab = creerEtablissement("Test Cycle");
        String fil = creerFiliere(etab, "GIN");

        // création : 201, Location, brouillon
        String cree = corps(mvc.perform(post("/api/concours").with(agent()).contentType(JSON)
                        .content(concours(etab, "Test Concours", CAL, offerte(fil, 50))))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/concours/")))
                .andExpect(jsonPath("$.statut").value("BROUILLON")));
        String id = JsonPath.read(cree, "$.id");
        String url = "/api/concours/" + id;

        // modification du brouillon
        mvc.perform(put(url).with(agent()).contentType(JSON)
                        .content(concours(etab, "Test Concours modifie", CAL, offerte(fil, 60))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.intitule").value("Test Concours modifie"))
                .andExpect(jsonPath("$.filieres[0].nombrePlaces").value(60));

        // publication
        mvc.perform(post(url + "/publication").with(agent()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.statut").value("PUBLIE"));

        // un concours publié n'est plus modifiable
        mvc.perform(put(url).with(agent()).contentType(JSON)
                        .content(concours(etab, "Test Autre", CAL, offerte(fil, 60))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONCOURS_NON_MODIFIABLE"));

        // le calendrier reste modifiable : prolongé (200), puis absurde (400)
        mvc.perform(put(url + "/calendrier").with(agent()).contentType(JSON)
                        .content(CAL.replace("2027-04-30T17", "2027-05-15T17")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.calendrier.clotureInscriptions").value("2027-05-15T17:00:00+01:00"));
        mvc.perform(put(url + "/calendrier").with(agent()).contentType(JSON)
                        .content(CAL.replace("2027-04-30T17:00:00+01:00", "2027-01-01T08:00:00+01:00")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CALENDRIER_INVALIDE"));

        // clôture, puis deuxième clôture et calendrier refusés
        mvc.perform(post(url + "/cloture").with(agent()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.statut").value("CLOTURE"));
        mvc.perform(post(url + "/cloture").with(agent()))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("ETAT_INVALIDE"));
        mvc.perform(put(url + "/calendrier").with(agent()).contentType(JSON).content(CAL))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CONCOURS_NON_MODIFIABLE"));
    }
}
