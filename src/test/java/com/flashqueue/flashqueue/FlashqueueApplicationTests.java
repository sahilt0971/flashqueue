package com.flashqueue.flashqueue;

import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class FlashqueueApplicationTests {

	@MockitoBean VectorStore vectorStore;
	@Test
	void contextLoads() {
	}

}
