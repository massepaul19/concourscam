package cm.concourscam.notification;

import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Les 4 routes du contrat notification-service.yaml. */
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private static final Pattern UUID_RE = Pattern.compile(
            "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$");
    private static final Set<String> TYPES_LOT = Set.of("CONVOCATION", "RESULTATS", "ANNONCE");

    private final NotificationRepository notifications;
    private final LotRepository lots;
    private final LotService lotService;
    private final MongoTemplate mongo;

    public NotificationController(NotificationRepository notifications, LotRepository lots,
                                  LotService lotService, MongoTemplate mongo) {
        this.notifications = notifications;
        this.lots = lots;
        this.lotService = lotService;
        this.mongo = mongo;
    }

    @GetMapping("/moi")
    public Pagination.PageReponse<Dto.NotificationDto> mesNotifications(
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        Utilisateur u = Utilisateur.courant();
        u.exiger("candidat");
        Pagination.verifier(page, size);
        Page<Notification> p = notifications.findByCandidatId(u.uuid().toString(),
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "creeLe")));
        return Pagination.page(p.getContent().stream().map(n -> Dto.de(n)).toList(),
                page, size, p.getTotalElements());
    }

    @GetMapping
    public Pagination.PageReponse<Dto.NotificationDto> lister(
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String canal, @RequestParam(required = false) String statut,
            @RequestParam(required = false) String candidatureId) {
        Utilisateur.courant().exiger("agent");
        Pagination.verifier(page, size);
        Canal c = lireEnum(Canal.class, "canal", canal);
        StatutNotification s = lireEnum(StatutNotification.class, "statut", statut);
        String idCandidature = Validation.nettoyer(candidatureId);
        if (idCandidature != null && !UUID_RE.matcher(idCandidature).matches()) {
            throw ApiException.invalide("candidatureId", "UUID attendu.");
        }
        Query q = new Query();
        if (c != null) q.addCriteria(Criteria.where("canal").is(c));
        if (s != null) q.addCriteria(Criteria.where("statut").is(s));
        if (idCandidature != null) q.addCriteria(Criteria.where("candidatureId").is(idCandidature));
        long total = mongo.count(q, Notification.class);
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "creeLe"));
        var contenu = mongo.find(q.with(pageable), Notification.class).stream().map(n -> Dto.de(n)).toList();
        return Pagination.page(contenu, page, size, total);
    }

    @PostMapping("/lots")
    public ResponseEntity<Dto.LotDto> lancerLot(@RequestBody Dto.LotRequete requete) {
        Utilisateur.courant().exiger("agent");
        if (requete == null) throw ApiException.invalide("corps", "Obligatoire.");
        new Validation()
                .requis("concoursId", requete.concoursId(), 36, 36)
                .motif("concoursId", requete.concoursId(), UUID_RE, "UUID attendu.")
                .valeur("type", requete.type(), TYPES_LOT)
                .optionnel("message", requete.message(), 160)
                .si("ANNONCE".equals(requete.type()) && Validation.nettoyer(requete.message()) == null,
                        "message", "Obligatoire pour une ANNONCE.")
                .lever();
        Lot lot = lotService.lancer(requete.concoursId().trim(), requete.type(),
                Validation.nettoyer(requete.message()));
        return ResponseEntity.accepted().body(Dto.de(lot));
    }

    @GetMapping("/lots/{id}")
    public Dto.LotDto lireLot(@PathVariable String id) {
        Utilisateur.courant().exiger("agent");
        return lots.findById(id).map(l -> Dto.de(l))
                .orElseThrow(() -> ApiException.introuvable("Lot introuvable."));
    }

    private static <E extends Enum<E>> E lireEnum(Class<E> type, String champ, String valeur) {
        if (valeur == null || valeur.isBlank()) return null;
        try {
            return Enum.valueOf(type, valeur.trim());
        } catch (IllegalArgumentException e) {
            throw ApiException.invalide(champ, "Valeur inconnue.");
        }
    }
}
