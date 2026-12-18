package com.tenpearls.contactmanagement.common.exception;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/** Checks what the exception handler writes to the log. */
class GlobalExceptionHandlerLoggingTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();
    private final Logger logger = (Logger) LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private ListAppender<ILoggingEvent> appender;

    @BeforeEach
    void startCapturingLogLines() {
        appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
    }

    @AfterEach
    void stopCapturingLogLines() {
        logger.detachAppender(appender);
    }

    @Test
    void aBadPathValueIsNeverWrittenToTheLog() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/contacts/ali@example.com");
        MethodArgumentTypeMismatchException problem = new MethodArgumentTypeMismatchException(
                "ali@example.com", Long.class, "id", null, new NumberFormatException());

        int status = handler.handleParameterTypeMismatch(problem, request).getStatusCode().value();

        assertThat(status).isEqualTo(400);
        assertThat(appender.list).isNotEmpty();
        assertThat(appender.list)
                .extracting(ILoggingEvent::getFormattedMessage)
                .allSatisfy(line -> assertThat(line).doesNotContain("ali@example.com"));
        assertThat(appender.list)
                .extracting(ILoggingEvent::getFormattedMessage)
                .anySatisfy(line -> assertThat(line).contains("'id'"));
    }
}
