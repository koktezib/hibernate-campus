package ru.campus;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.campus.api.CatalogController;
import ru.campus.api.HomeworkController;
import ru.campus.api.QuizController;
import ru.campus.service.CatalogService;
import ru.campus.service.HomeworkService;
import ru.campus.service.QuizService;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({CatalogController.class, HomeworkController.class, QuizController.class})
class ApiValidationTest {
    @Autowired MockMvc http;
    @MockitoBean CatalogService catalog;
    @MockitoBean HomeworkService homework;
    @MockitoBean QuizService quizzes;

    @Test
    void fractionalGradeIsRejectedBeforeUpdatingTheSubmission() throws Exception {
        http.perform(patch("/api/submissions/42").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"teacherId":1,"score":10.9,"feedback":"Checked"}
                        """))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(homework);
    }

    @Test
    void numericRoleIsRejectedBeforeCreatingTheUser() throws Exception {
        http.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name":"Ivan","email":"ivan@example.org","role":1}
                        """))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(catalog);
    }

    @Test
    void twoAnswersForTheSameQuestionAreRejected() throws Exception {
        http.perform(post("/api/quizzes/4/attempts").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"studentId":2,"answers":{"7":11,"7":12}}
                        """))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(quizzes);
    }

    @Test
    void aSecondJsonDocumentIsRejectedBeforeProcessingTheFirst() throws Exception {
        http.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name":"Ivan","email":"ivan@example.org","role":"STUDENT"} {}
                        """))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(catalog);
    }
}
