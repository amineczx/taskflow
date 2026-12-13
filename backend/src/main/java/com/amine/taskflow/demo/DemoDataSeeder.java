package com.amine.taskflow.demo;

import com.amine.taskflow.auth.AuthService;
import com.amine.taskflow.auth.dto.RegisterRequest;
import com.amine.taskflow.board.BoardService;
import com.amine.taskflow.board.dto.CreateBoardRequest;
import com.amine.taskflow.card.CardService;
import com.amine.taskflow.card.dto.UpdateCardRequest;
import com.amine.taskflow.checklist.ChecklistService;
import com.amine.taskflow.checklist.dto.UpdateChecklistItemRequest;
import com.amine.taskflow.comment.CommentService;
import com.amine.taskflow.label.LabelService;
import com.amine.taskflow.label.dto.LabelRequest;
import com.amine.taskflow.list.BoardListService;
import com.amine.taskflow.member.InvitationService;
import com.amine.taskflow.member.Role;
import com.amine.taskflow.member.dto.InviteRequest;
import com.amine.taskflow.user.UserRepository;
import com.amine.taskflow.workspace.WorkspaceService;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.stereotype.Component;

/**
 * Fills an empty database with something to look at. It goes through the services, so the demo boards
 * have a real history and notifications. The accounts and their password are public on purpose:
 * never enable this on an instance holding real data.
 */
@Slf4j
@Component
@ConditionalOnBooleanProperty("app.demo-data")
@RequiredArgsConstructor
class DemoDataSeeder implements ApplicationRunner {

    private static final String EMAIL = "demo@taskflow.dev";
    private static final String COLLEAGUE_EMAIL = "sara@taskflow.dev";
    private static final String DEMO_PASSWORD = "demo1234";

    private final UserRepository users;
    private final AuthService authService;
    private final WorkspaceService workspaceService;
    private final InvitationService invitationService;
    private final BoardService boardService;
    private final BoardListService listService;
    private final CardService cardService;
    private final LabelService labelService;
    private final ChecklistService checklistService;
    private final CommentService commentService;
    private final Clock clock;

    private record Team(Long demo, Long sara) {
    }

    @Override
    public void run(ApplicationArguments args) {
        if (users.existsByEmailIgnoreCase(EMAIL)) {
            return;
        }
        Team team = new Team(account(EMAIL, "demo"), account(COLLEAGUE_EMAIL, "sara"));
        Long workspace = workspaceService.create(team.demo(), "Studio Atlas").id();
        String token = invitationService
                .invite(workspace, team.demo(), new InviteRequest(COLLEAGUE_EMAIL, Role.ADMIN)).token();
        invitationService.accept(token, team.sara());

        productBoard(workspace, team);
        launchBoard(workspace, team);
        log.info("Demo data created: sign in with {}", EMAIL);
    }

    private Long account(String email, String username) {
        return authService.register(new RegisterRequest(email, username, DEMO_PASSWORD)).user().id();
    }

    private void productBoard(Long workspace, Team team) {
        Long board = boardService
                .create(workspace, team.demo(), new CreateBoardRequest("Application mobile", "#2563eb")).id();
        Long bug = label(board, team, "Bug", "#dc2626");
        Long design = label(board, team, "Design", "#9333ea");
        Long feature = label(board, team, "Fonctionnalité", "#059669");
        Long ideas = list(board, team, "Idées");
        Long todo = list(board, team, "À faire");
        Long doing = list(board, team, "En cours");
        Long done = list(board, team, "Terminé");

        card(ideas, team, "Mode hors connexion", null, null, null, List.of(feature));
        card(ideas, team, "Widget pour l'écran d'accueil", null, null, null, List.of(design));
        card(todo, team, "Écran de réinitialisation du mot de passe",
                "Envoyer un lien valable une heure et confirmer le changement par email.", team.demo(),
                Duration.ofDays(3), List.of(feature));
        card(todo, team, "Le clavier masque le bouton de connexion", "Reproduit sur les petits écrans.",
                team.sara(), Duration.ofHours(20), List.of(bug));
        Long onboarding = card(doing, team, "Parcours d'accueil en trois étapes",
                "Présenter les espaces, les tableaux puis l'invitation d'un collègue.", team.demo(),
                Duration.ofDays(5), List.of(design, feature));
        checklist(onboarding, team, "Maquettes validées", true);
        checklist(onboarding, team, "Intégration des écrans", false);
        checklist(onboarding, team, "Tests sur appareil", false);
        commentService.add(onboarding, team.sara(), "@demo les maquettes sont prêtes, tu peux les relire ?");
        commentService.add(onboarding, team.demo(), "Vu, je commence l'intégration.");
        card(done, team, "Charte graphique", null, team.sara(), null, List.of(design));
        card(done, team, "Connexion par email", null, team.demo(), null, List.of(feature));
    }

    private void launchBoard(Long workspace, Team team) {
        Long board = boardService
                .create(workspace, team.demo(), new CreateBoardRequest("Lancement du site", "#d97706")).id();
        Long content = label(board, team, "Contenu", "#0891b2");
        Long urgent = label(board, team, "Urgent", "#dc2626");
        Long todo = list(board, team, "À faire");
        Long review = list(board, team, "En relecture");
        Long done = list(board, team, "Publié");

        card(todo, team, "Rédiger la page tarifs", null, team.sara(), Duration.ofDays(2), List.of(content));
        card(todo, team, "Configurer le nom de domaine", null, team.demo(), Duration.ofDays(-1), List.of(urgent));
        Long home = card(review, team, "Texte de la page d'accueil", "Version courte, orientée bénéfices.",
                team.demo(), Duration.ofDays(1), List.of(content));
        checklist(home, team, "Titre et accroche", true);
        checklist(home, team, "Témoignages", false);
        card(done, team, "Choix de l'hébergeur", null, team.demo(), null, List.of());
    }

    private Long label(Long board, Team team, String name, String color) {
        return labelService.create(board, team.demo(), new LabelRequest(name, color)).id();
    }

    private Long list(Long board, Team team, String title) {
        return listService.create(board, team.demo(), title).id();
    }

    private Long card(Long list, Team team, String title, String description, Long assignee, Duration dueIn,
            List<Long> labels) {
        Long card = cardService.create(list, team.demo(), title).id();
        if (description != null || assignee != null || dueIn != null) {
            cardService.update(card, team.demo(), new UpdateCardRequest(title, description,
                    dueIn == null ? null : clock.instant().plus(dueIn), assignee, 0L));
        }
        labels.forEach(label -> cardService.addLabel(card, team.demo(), label));
        return card;
    }

    private void checklist(Long card, Team team, String text, boolean done) {
        Long item = checklistService.add(card, team.demo(), text).id();
        if (done) {
            checklistService.update(item, team.demo(), new UpdateChecklistItemRequest(null, true));
        }
    }
}
