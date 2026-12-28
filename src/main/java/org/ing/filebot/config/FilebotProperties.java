package org.ing.filebot.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "filebot")
public class FilebotProperties {

    /**
     * Sandboxed base directory where all filebot file operations are confined.
     */
    private String workspaceDir = "./filebot-workspace";

    /**
     * Allowed base directory for loading rule JSON files via execute-from-file endpoint.
     */
    private String rulesFileDir = ".";
}
