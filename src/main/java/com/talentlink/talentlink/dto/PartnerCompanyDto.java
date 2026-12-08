package com.talentlink.talentlink.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * DTO cho Form xem và sửa Thông tin công ty của Đối tác (Task T4E7AB0):
 * Tên công ty, lĩnh vực, quy mô, địa chỉ, website, giới thiệu.
 */
public class PartnerCompanyDto {

    @NotBlank(message = "Vui lòng nhập tên công ty")
    @Size(min = 2, max = 150, message = "Tên công ty phải từ 2 đến 150 ký tự")
    private String companyName;

    @NotBlank(message = "Vui lòng nhập hoặc chọn lĩnh vực hoạt động")
    @Size(max = 120, message = "Lĩnh vực không được vượt quá 120 ký tự")
    private String industry;

    @NotBlank(message = "Vui lòng chọn quy mô công ty")
    @Size(max = 50, message = "Quy mô công ty không được vượt quá 50 ký tự")
    private String companySize;

    @NotBlank(message = "Vui lòng nhập địa chỉ công ty")
    @Size(max = 255, message = "Địa chỉ không được vượt quá 255 ký tự")
    private String address;

    @Size(max = 255, message = "Website không được vượt quá 255 ký tự")
    @Pattern(
            regexp = "^$|^(https?://)[\\w.-]+(?:\\.[\\w\\.-]+)+[/\\w\\-._~:?#@!$&'()*+,;=]*$",
            message = "Website không hợp lệ (cần bắt đầu bằng http:// hoặc https://)"
    )
    private String website;

    @NotBlank(message = "Vui lòng nhập đoạn giới thiệu về công ty")
    @Size(min = 10, max = 3000, message = "Giới thiệu công ty phải từ 10 đến 3000 ký tự")
    private String description;

    public PartnerCompanyDto() {
    }

    public String getCompanyName() {
        return companyName;
    }

    public void setCompanyName(String companyName) {
        this.companyName = companyName;
    }

    public String getIndustry() {
        return industry;
    }

    public void setIndustry(String industry) {
        this.industry = industry;
    }

    public String getCompanySize() {
        return companySize;
    }

    public void setCompanySize(String companySize) {
        this.companySize = companySize;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getWebsite() {
        return website;
    }

    public void setWebsite(String website) {
        this.website = website;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
