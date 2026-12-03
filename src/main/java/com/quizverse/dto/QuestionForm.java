package com.quizverse.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class QuestionForm {

    @NotBlank(message = "Question text is required")
    @Size(max = 500, message = "Question is too long")
    private String text;

    @Size(min = 4, max = 4, message = "Exactly four options are required")
    private List<@NotBlank(message = "Option text is required") @Size(max = 200) String> options =
            new ArrayList<>(Arrays.asList("", "", "", ""));

    @NotNull(message = "Select the correct answer")
    @Min(0)
    @Max(3)
    private Integer correctIndex = 0;

    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
    public List<String> getOptions() { return options; }
    public void setOptions(List<String> options) { this.options = options; }
    public Integer getCorrectIndex() { return correctIndex; }
    public void setCorrectIndex(Integer correctIndex) { this.correctIndex = correctIndex; }
}
