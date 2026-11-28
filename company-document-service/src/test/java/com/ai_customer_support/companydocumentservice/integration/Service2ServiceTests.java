package com.ai_customer_support.companydocumentservice.integration;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.wiremock.spring.ConfigureWireMock;
import org.wiremock.spring.EnableWireMock;
import org.wiremock.spring.InjectWireMock;

import com.ai_customer_support.companydocumentservice.dto.CompanyDto;
import com.ai_customer_support.companydocumentservice.exception.CompanyServiceException;
import com.ai_customer_support.companydocumentservice.exception.CompanyServiceNetworkException;
import com.ai_customer_support.companydocumentservice.service.RestService;
import com.github.tomakehurst.wiremock.WireMockServer;
import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;

@SpringBootTest
@EnableWireMock({
    @ConfigureWireMock(
        name = "company-service",
        baseUrlProperties = "services.company.url"
    )
})
public class Service2ServiceTests {

    @Autowired
    private RestService restService;

    @InjectWireMock("company-service")
    private WireMockServer companyWireMockServer;

    @Test
    void shouldReturnCompanyDtoWhenGivenValidCompanyId() {
        //Given
        String companyId = "12345-12345";

        companyWireMockServer.stubFor(get(urlEqualTo("/api/company/" + companyId))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                    "id": "12345-12345",
                                    "name": "Sample Company",
                                    "authorizedPersonEmail": "auth@samplecorp.com",
                                    "knowledgeVersion": 1,
                                    "createdAt": "2024-06-01 12:00:00",
                                    "updatedAt": "2024-06-01 12:00:00"
                                }
                                """)));

        CompanyDto response = restService.getCompany(companyId);

        Assertions.assertThat(response.authorizedPersonEmail()).isEqualTo("auth@samplecorp.com");
    }

    @Test
    void shouldReturnExceptionWhenGetCompanyByIdThrowsA500Error() {
        // Given
        String companyId = "12345-12345";

        companyWireMockServer.stubFor(get(urlEqualTo("/api/company/" + companyId))
                .willReturn(aResponse()
                        .withStatus(500)
        ));

        Assertions.assertThatThrownBy(() -> restService.getCompany(companyId))
                .isInstanceOf(CompanyServiceException.class);

    }

    @Test
    void shouldReturnNetworkExceptionWhenGetCompanyByIdThrowsATimeoutError() {
        // Given
        String companyId = "12345-12345";

        companyWireMockServer.stubFor(get(urlEqualTo("/api/company/" + companyId))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withFixedDelay(3000)));

        Assertions.assertThatThrownBy(() -> restService.getCompany(companyId))
                .isInstanceOf(CompanyServiceNetworkException.class);

    }

}
