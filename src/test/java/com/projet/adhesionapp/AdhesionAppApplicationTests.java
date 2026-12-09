package com.projet.adhesionapp;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
    "spring.datasource.url=${TEST_DATABASE_URL:jdbc:postgresql://127.0.0.1:5432/adhesion_context_test}",
    "spring.datasource.username=${TEST_DATABASE_USER:context_ci}",
    "spring.datasource.password=${TEST_DATABASE_PASSWORD:isolated-context-ci}",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "app.bootstrap-admin.email=",
    "app.bootstrap-admin.password="
})
class AdhesionAppApplicationTests {

    @Test
    void contextLoads() {
    }

}
