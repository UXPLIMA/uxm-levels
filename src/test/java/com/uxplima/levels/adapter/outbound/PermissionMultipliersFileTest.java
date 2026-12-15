package com.uxplima.levels.adapter.outbound;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.uxplima.levels.domain.PermissionMultiplier;
import com.uxplima.uxmlib.config.HoconConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PermissionMultipliersFileTest {

    @Test
    void aNodeWithDotsKeepsItsMultiplier(@TempDir Path data) throws IOException {
        Path file = data.resolve("config.conf");
        Files.writeString(file, """
                experience {
                  permission-multipliers {
                    "uxmlevels.multiplier.vip" = 1.1
                    "uxmlevels.multiplier.mvip_plus_plus" = 1.5
                  }
                }
                """);

        assertThat(PluginSettings.readPermissionMultipliers(HoconConfig.load(file)))
                .containsExactlyInAnyOrder(
                        new PermissionMultiplier("uxmlevels.multiplier.vip", 1.1d),
                        new PermissionMultiplier("uxmlevels.multiplier.mvip_plus_plus", 1.5d));
    }
}
