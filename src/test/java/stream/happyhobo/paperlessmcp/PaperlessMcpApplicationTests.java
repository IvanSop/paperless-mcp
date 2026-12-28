package stream.happyhobo.paperlessmcp;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = { "paperless.token=test-token", "mcp.auth.token=test-mcp-token" })
class PaperlessMcpApplicationTests {

	@Test
	void contextLoads() {
	}

}
