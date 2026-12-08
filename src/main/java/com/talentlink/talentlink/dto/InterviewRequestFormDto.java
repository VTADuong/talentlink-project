package com.talentlink.talentlink.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * DTO Form Đối tác gửi yêu cầu phỏng vấn cho ứng viên (Task T4E7AB4):
 * - vị trí (positionTitle)
 * - hình thức (ONLINE / OFFLINE)
 * - thời gian đề xuất (proposedTime — phải sau thời điểm hiện tại)
 * - ghi chú (note)
 */
public class InterviewRequestFormDto {

    @NotBlank(message = "Vui lòng nhập vị trí tuyển dụng phỏng vấn")
    @Size(max = 150, message = "Vị trí phỏng vấn không được vượt quá 150 ký tự")
    private String positionTitle;

    @NotBlank(message = "Vui lòng chọn hình thức phỏng vấn (Online hoặc Offline)")
    @Pattern(regexp = "ONLINE|OFFLINE", message = "Hình thức phỏng vấn chỉ nhận ONLINE hoặc OFFLINE")
    private String interviewMode = "ONLINE";

    @NotNull(message = "Vui lòng chọn thời gian đề xuất phỏng vấn")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime proposedTime;

    @Size(max = 1500, message = "Ghi chú không được vượt quá 1500 ký tự")
    private String note;

    public InterviewRequestFormDto() {
    }

    public String getPositionTitle() {
        return positionTitle;
    }

    public void setPositionTitle(String positionTitle) {
        this.positionTitle = positionTitle;
    }

    public String getInterviewMode() {
        return interviewMode;
    }

    public void setInterviewMode(String interviewMode) {
        this.interviewMode = interviewMode;
    }

    public LocalDateTime getProposedTime() {
        return proposedTime;
    }

    public void setProposedTime(LocalDateTime proposedTime) {
        this.proposedTime = proposedTime;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }
}
