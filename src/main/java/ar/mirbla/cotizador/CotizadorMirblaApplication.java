package ar.mirbla.cotizador;

import ar.mirbla.cotizador.imagen.config.R2Properties;
import ar.mirbla.cotizador.pdf.config.PdfProperties;
import ar.mirbla.cotizador.pdf.config.StorageProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties({PdfProperties.class, StorageProperties.class, R2Properties.class})
public class CotizadorMirblaApplication {

	public static void main(String[] args) {
		SpringApplication.run(CotizadorMirblaApplication.class, args);
	}

}
