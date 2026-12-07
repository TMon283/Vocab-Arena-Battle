package com.vocabarena;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling // BattleService.tick: the server clock of running matches
public class VocabArenaApplication {

    public static void main(String[] args) {
        SpringApplication.run(VocabArenaApplication.class, args);
    }
}
