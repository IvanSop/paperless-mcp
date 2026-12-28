package stream.happyhobo.paperlessmcp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class PaperlessMcpApplication {

	public static void main(String[] args) {
		SpringApplication.run(PaperlessMcpApplication.class, args);
	}

}
