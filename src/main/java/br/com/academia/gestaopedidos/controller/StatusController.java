package br.com.academia.gestaopedidos.controller;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import org.springframework.boot.info.BuildProperties;
import org.springframework.boot.info.GitProperties;
import org.springframework.core.env.Environment;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class StatusController {

    private static final Pattern COMMIT_ID = Pattern.compile("[0-9a-fA-F]{40}");

    private final BuildProperties build;
    private final Environment environment;
    private final Optional<GitProperties> git;

    public StatusController(BuildProperties build, Environment environment, Optional<GitProperties> git) {
        this.build = build;
        this.environment = environment;
        this.git = git;
    }

    @GetMapping("/status")
    public ApplicationStatus status() {
        String[] profiles = environment.getActiveProfiles();
        if (profiles.length == 0) {
            profiles = environment.getDefaultProfiles();
        }

        String commit = git.map(GitProperties::getCommitId)
                .filter(StatusController::isCommitId)
                .or(() -> Optional.ofNullable(environment.getProperty("RENDER_GIT_COMMIT"))
                        .filter(StatusController::isCommitId))
                .orElse(null);

        return new ApplicationStatus(build.getName(), build.getVersion(), "ok", String.join(",", profiles), commit);
    }

    @GetMapping("/api/status")
    public Map<String, String> legacyStatus() {
        return Map.of("status", "ok", "aplicacao", build.getName());
    }

    private static boolean isCommitId(String value) {
        return COMMIT_ID.matcher(value).matches();
    }

    public record ApplicationStatus(
            String application,
            String version,
            String status,
            String environment,
            @JsonInclude(JsonInclude.Include.ALWAYS) String commit) {
    }
}
