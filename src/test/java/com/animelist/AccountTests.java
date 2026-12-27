package com.animelist;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.animelist.dto.request.UserRequestDto;
import com.animelist.dto.response.ImportReport;
import com.animelist.dto.response.ListEntry;
import com.animelist.exception.AccountException;
import com.animelist.exception.ListFileException;
import com.animelist.model.Anime;
import com.animelist.model.Order.ListStatus;
import com.animelist.model.Role.RoleName;
import com.animelist.model.User;
import com.animelist.repository.AnimeRepository;
import com.animelist.service.InvitationService;
import com.animelist.service.ListImportService;
import com.animelist.service.PersonalListService;
import com.animelist.service.RoleService;
import com.animelist.service.UserService;
import jakarta.persistence.EntityManager;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.GZIPOutputStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

/** Rights, passwords and the import of lists. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AccountTests {
    private static final String LOGIN = "importer";
    private static final String PASSWORD = "old password";
    private static final RequestPostProcessor USER = user(LOGIN).authorities(() -> "USER");
    private static final RequestPostProcessor ADMIN = user("helper").authorities(() -> "ADMIN");
    private static final RequestPostProcessor OWNER =
            user("chief").authorities(() -> "ADMIN", () -> "OWNER");

    @Autowired
    private MockMvc mvc;
    @Autowired
    private UserService userService;
    @Autowired
    private RoleService roleService;
    @Autowired
    private InvitationService invitationService;
    @Autowired
    private ListImportService importService;
    @Autowired
    private PersonalListService listService;
    @Autowired
    private AnimeRepository animeRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private EntityManager entityManager;
    private User account;

    @BeforeEach
    void createAccounts() {
        account = add(LOGIN, RoleName.USER);
        add("helper", RoleName.ADMIN);
        add("chief", RoleName.ADMIN, RoleName.OWNER);
    }

    @Test
    void onlyTheOwnerChangesRights() throws Exception {
        String url = "/admin/users/" + account.getId() + "/admin";
        for (RequestPostProcessor other : List.of(USER, ADMIN)) {
            mvc.perform(post(url).param("value", "true").with(csrf()).with(other))
                    .andExpect(status().isForbidden());
            mvc.perform(get("/users").with(other)).andExpect(status().isOk())
                    .andExpect(content().string(containsString(LOGIN)))
                    .andExpect(content().string(not(containsString("Сделать админом"))));
        }
        assertThat(account.isAdmin()).isFalse();

        mvc.perform(get("/users").with(OWNER))
                .andExpect(content().string(containsString("Сделать админом")));
        mvc.perform(post(url).param("value", "true").with(csrf()).with(OWNER))
                .andExpect(status().is3xxRedirection());
        assertThat(account.isAdmin()).isTrue();
        mvc.perform(post(url).param("value", "false").with(csrf()).with(OWNER));
        assertThat(account.isAdmin()).isFalse();
    }

    @Test
    void ownerKeepsTheRights() {
        User owner = userService.findByLogin("chief").orElseThrow();
        assertThatThrownBy(() -> userService.setAdmin(owner.getId(), false))
                .isInstanceOf(AccountException.class);
        assertThat(owner.isOwner()).isTrue();
    }

    @Test
    void firstAdministratorIsTheOwner() {
        entityManager.createNativeQuery("DELETE FROM users_roles WHERE role_id IN "
                + "(SELECT id FROM roles WHERE name = 'OWNER')").executeUpdate();
        entityManager.flush();
        UserRequestDto request = new UserRequestDto();
        request.setLogin("very-first");
        request.setPassword(PASSWORD);
        User first = invitationService.register(
                invitationService.getForFirstAdmin().getCode(), request);
        assertThat(first.isOwner()).isTrue();
        assertThat(first.isAdmin()).isTrue();
    }

    @Test
    void changeOfRightsEndsTheSession() throws Exception {
        MockHttpSession session = signIn(PASSWORD);
        mvc.perform(get("/people").session(session)).andExpect(status().isOk());
        userService.setAdmin(account.getId(), true);
        mvc.perform(get("/people").session(session))
                .andExpect(redirectedUrl("/login?changed"));
    }

    @Test
    void passwordNeedsTheOldOneAndConfirmation() throws Exception {
        changePassword("wrong", "new password", "new password", "Старый пароль введён неверно.");
        changePassword(PASSWORD, "new password", "other password",
                "Новый пароль и подтверждение не совпадают.");
        changePassword(PASSWORD, "short", "short", "Новый пароль: от 8 до 40 символов.");
        assertThat(passwordEncoder.matches(PASSWORD, account.getPassword())).isTrue();

        MockHttpSession other = signIn(PASSWORD);
        MockHttpSession current = signIn(PASSWORD);
        mvc.perform(post("/account/password").session(current).with(csrf())
                        .param("oldPassword", PASSWORD).param("newPassword", "new password")
                        .param("repeatPassword", "new password"))
                .andExpect(flash().attributeExists("passwordMessage"));
        assertThat(passwordEncoder.matches("new password", account.getPassword())).isTrue();
        mvc.perform(get("/people").session(current)).andExpect(status().isOk());
        mvc.perform(get("/people").session(other)).andExpect(redirectedUrl("/login?changed"));
    }

    @Test
    void shikimoriListIsImported() {
        ImportReport report = importJson("""
                [{"target_title": "Shingeki no Kyojin", "target_title_ru": "Атака титанов",
                  "target_id": 16498, "target_type": "Anime", "score": 9, "status": "completed",
                  "rewatches": 2, "episodes": 0, "text": "Моя заметка"},
                 {"target_title": "Shingeki no Kyojin Season 2", "target_id": 25777,
                  "target_type": "Anime", "score": 0, "status": "rewatching", "episodes": 999,
                  "text": null},
                 {"target_title": "Не из каталога", "target_id": 999999, "target_type": "Anime",
                  "score": 5, "status": "planned", "episodes": 0, "text": ""},
                 {"target_title": "Странный статус", "target_id": 1, "status": "lost"},
                 {"target_title": "Повтор", "target_id": 16498, "status": "planned"}]""", false);

        assertThat(report.total()).isEqualTo(5);
        assertThat(report.added()).isEqualTo(2);
        assertThat(report.missing()).extracting(ImportReport.Line::title)
                .containsExactly("Не из каталога");
        assertThat(report.broken()).extracting(ImportReport.Line::note).satisfiesExactly(
                note -> assertThat(note).contains("«lost»"),
                note -> assertThat(note).startsWith("Повтор"));
        Anime first = byNumber("16498");
        ListEntry entry = listService.findEntry(LOGIN, first.getId()).orElseThrow();
        assertThat(entry.status()).isEqualTo(ListStatus.COMPLETED);
        assertThat(entry.episodesWatched()).isEqualTo(first.getReleasedEpisodes());
        assertThat(entry.score()).isEqualTo(9);
        assertThat(entry.note()).isEqualTo("Моя заметка");
        assertThat(entry.notePublic()).isFalse();
        Anime second = byNumber("25777");
        assertThat(listService.findEntry(LOGIN, second.getId()).orElseThrow().episodesWatched())
                .isEqualTo(second.getReleasedEpisodes());
        assertThat(report.changed()).singleElement().satisfies(line ->
                assertThat(line.note()).contains("Пересматриваю", "999"));
    }

    @Test
    void existingEntriesChangeOnlyWhenAsked() {
        Long id = byNumber("16498").getId();
        listService.setStatus(LOGIN, id, ListStatus.DROPPED);
        listService.rate(LOGIN, id, 3);
        String file = """
                [{"target_title": "Shingeki no Kyojin", "target_id": 16498, "score": 9,
                  "status": "completed", "episodes": 25}]""";

        assertThat(importJson(file, false).kept()).hasSize(1);
        assertThat(listService.findEntry(LOGIN, id).orElseThrow().status())
                .isEqualTo(ListStatus.DROPPED);
        assertThat(listService.findScore(LOGIN, id)).contains(3);

        assertThat(importJson(file, true).updated()).isEqualTo(1);
        assertThat(listService.findEntry(LOGIN, id).orElseThrow().status())
                .isEqualTo(ListStatus.COMPLETED);
        assertThat(listService.findScore(LOGIN, id)).contains(9);
    }

    @Test
    void myAnimeListFileIsImportedAlsoPacked() throws IOException {
        byte[] file = """
                <?xml version="1.0" encoding="UTF-8" ?>
                <myanimelist><myinfo><user_export_type>1</user_export_type></myinfo>
                <anime><series_animedb_id>16498</series_animedb_id>
                <series_title><![CDATA[Shingeki no Kyojin]]></series_title>
                <my_watched_episodes>4</my_watched_episodes><my_score>7</my_score>
                <my_status>On-Hold</my_status><my_comments><![CDATA[]]></my_comments></anime>
                </myanimelist>""".getBytes(StandardCharsets.UTF_8);
        ByteArrayOutputStream packed = new ByteArrayOutputStream();
        try (GZIPOutputStream gzip = new GZIPOutputStream(packed)) {
            gzip.write(file);
        }
        assertThat(importService.importList(LOGIN, packed.toByteArray(), false).added())
                .isEqualTo(1);
        ListEntry entry = listService.findEntry(LOGIN, byNumber("16498").getId()).orElseThrow();
        assertThat(entry.status()).isEqualTo(ListStatus.ON_HOLD);
        assertThat(entry.episodesWatched()).isEqualTo(4);
        assertThat(entry.score()).isEqualTo(7);
        assertThat(importService.importList(LOGIN, file, false).kept()).hasSize(1);
    }

    @Test
    void otherFilesAreRefused() throws Exception {
        for (String file : List.of("", "просто текст", "[]", "[{", "<html></html>",
                "<!DOCTYPE a [<!ENTITY x SYSTEM \"file:///etc/passwd\">]><a><anime>&x;</anime></a>")) {
            assertThatThrownBy(() -> importJson(file, false)).as(file)
                    .isInstanceOf(ListFileException.class);
        }
        mvc.perform(multipart("/account/import")
                        .file(new MockMultipartFile("file", "просто текст".getBytes()))
                        .with(csrf()).with(USER))
                .andExpect(redirectedUrl("/account/import"))
                .andExpect(flash().attributeExists("fileError"));
    }

    private ImportReport importJson(String file, boolean update) {
        return importService.importList(LOGIN, file.getBytes(StandardCharsets.UTF_8), update);
    }

    private Anime byNumber(String malId) {
        return animeRepository.findMyAnimeListIds().stream()
                .filter(link -> link.externalId().equals(malId)).findFirst()
                .flatMap(link -> animeRepository.findById(link.animeId())).orElseThrow();
    }

    private void changePassword(String old, String fresh, String repeated, String problem)
            throws Exception {
        mvc.perform(post("/account/password").with(csrf()).with(USER).param("oldPassword", old)
                        .param("newPassword", fresh).param("repeatPassword", repeated))
                .andExpect(flash().attribute("passwordErrors", List.of(problem)));
    }

    private MockHttpSession signIn(String password) throws Exception {
        return (MockHttpSession) mvc.perform(post("/login").with(csrf())
                        .param("username", LOGIN).param("password", password))
                .andExpect(redirectedUrl("/")).andReturn().getRequest().getSession();
    }

    private User add(String login, RoleName... roles) {
        User user = new User();
        user.setLogin(login);
        user.setPassword(PASSWORD);
        user.setRoles(new HashSet<>());
        Set.of(roles).forEach(role -> user.getRoles().add(roleService.getByName(role)));
        return userService.add(user);
    }
}
