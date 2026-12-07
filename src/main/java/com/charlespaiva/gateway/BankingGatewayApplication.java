package com.charlespaiva.gateway;

import io.quarkus.runtime.Quarkus;
import io.quarkus.runtime.QuarkusApplication;
import io.quarkus.runtime.annotations.QuarkusMain;
import org.jboss.logging.Logger;

@QuarkusMain
public class BankingGatewayApplication implements QuarkusApplication {

    private static final Logger LOG = Logger.getLogger(BankingGatewayApplication.class);

    public static void main(String... args) {
        Quarkus.run(BankingGatewayApplication.class, args);
    }

    @Override
    public int run(String... args) {
        LOG.info("Banking Integration Gateway iniciado e aguardando requisicoes em /api/v1 (Swagger UI: /q/swagger-ui)");
        Quarkus.waitForExit();
        return 0;
    }
}
