package com.talentlink.talentlink.controller;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Controller hiển thị các trang lỗi thân thiện (403, 404, 500, error).
 */
@Controller
public class ErrorPageController {

    @GetMapping("/error/403")
    public String accessDenied(HttpServletResponse response, Model model) {
        response.setStatus(HttpStatus.FORBIDDEN.value());
        model.addAttribute("errorCode", 403);
        model.addAttribute("errorTitle", "Truy cập bị từ chối");
        model.addAttribute("userFriendlyMessage",
                "Tài khoản của bạn không có quyền thực hiện thao tác hoặc truy cập trang này.");
        return "error/403";
    }

    @GetMapping("/error/404")
    public String notFoundPage(HttpServletResponse response, Model model) {
        response.setStatus(HttpStatus.NOT_FOUND.value());
        model.addAttribute("errorCode", 404);
        model.addAttribute("errorTitle", "Không tìm thấy trang hoặc dữ liệu");
        model.addAttribute("userFriendlyMessage",
                "Trang hoặc đường dẫn bạn yêu cầu không tồn tại hoặc đã bị di chuyển.");
        return "error/404";
    }

    @GetMapping("/error/500")
    public String serverErrorPage(HttpServletResponse response, Model model) {
        response.setStatus(HttpStatus.INTERNAL_SERVER_ERROR.value());
        model.addAttribute("errorCode", 500);
        model.addAttribute("errorTitle", "Đã xảy ra lỗi hệ thống");
        model.addAttribute("userFriendlyMessage",
                "Hệ thống đang gặp sự cố tạm thời khi xử lý yêu cầu của bạn. Vui lòng thử lại sau.");
        return "error/500";
    }

    @GetMapping("/error/error")
    public String genericErrorPage(HttpServletResponse response, Model model) {
        response.setStatus(HttpStatus.BAD_REQUEST.value());
        model.addAttribute("errorCode", 400);
        model.addAttribute("errorTitle", "Không thể thực hiện yêu cầu");
        model.addAttribute("userFriendlyMessage",
                "Yêu cầu của bạn không thể được xử lý vào lúc này. Vui lòng kiểm tra lại thao tác và thử lại.");
        return "error/error";
    }
}
