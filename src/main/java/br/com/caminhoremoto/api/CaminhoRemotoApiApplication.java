package br.com.caminhoremoto.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

// O agendamento confere de tempos em tempos se já é hora de buscar vagas novas (veja CatalogoDeVagas).
@EnableScheduling
@SpringBootApplication
public class CaminhoRemotoApiApplication {

	public static void main(String[] args) {
		SpringApplication.run(CaminhoRemotoApiApplication.class, args);
	}

}
