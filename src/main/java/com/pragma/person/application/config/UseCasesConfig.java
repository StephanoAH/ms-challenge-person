package com.pragma.person.application.config;

import com.pragma.person.domain.api.PersonServicePort;
import com.pragma.person.domain.spi.BootcampGatewayPort;
import com.pragma.person.domain.spi.PersonPersistencePort;
import com.pragma.person.domain.spi.ReportGatewayPort;
import com.pragma.person.domain.usecase.PersonUseCase;
import com.pragma.person.infrastructure.adapters.external.BootcampGatewayAdapter;
import com.pragma.person.infrastructure.adapters.external.ReportGatewayAdapter;
import com.pragma.person.infrastructure.adapters.persistenceadapter.PersonPersistenceAdapter;
import com.pragma.person.infrastructure.adapters.persistenceadapter.mapper.PersonEntityMapper;
import com.pragma.person.infrastructure.adapters.persistenceadapter.repository.BootcampPersonRepository;
import com.pragma.person.infrastructure.adapters.persistenceadapter.repository.PersonRepository;
import com.pragma.person.infrastructure.adapters.persistenceadapter.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
@RequiredArgsConstructor
public class UseCasesConfig {

    private final PersonRepository personRepository;
    private final BootcampPersonRepository bootcampPersonRepository;
    private final RoleRepository roleRepository;
    private final PersonEntityMapper mapper;

    @Bean
    public PersonPersistencePort personPersistencePort() {
        return new PersonPersistenceAdapter(personRepository, bootcampPersonRepository, roleRepository, mapper);
    }

    @Bean
    public BootcampGatewayPort bootcampGatewayPort(@Qualifier("bootcampWebClient") WebClient bootcampWebClient) {
        return new BootcampGatewayAdapter(bootcampWebClient);
    }

    @Bean
    public ReportGatewayPort reportGatewayPort(@Qualifier("reportWebClient") WebClient reportWebClient) {
        return new ReportGatewayAdapter(reportWebClient);
    }

    @Bean
    public PersonServicePort personServicePort(PersonPersistencePort persistencePort,
                                               BootcampGatewayPort bootcampGatewayPort,
                                               ReportGatewayPort reportGatewayPort) {
        return new PersonUseCase(persistencePort, bootcampGatewayPort, reportGatewayPort);
    }
}
