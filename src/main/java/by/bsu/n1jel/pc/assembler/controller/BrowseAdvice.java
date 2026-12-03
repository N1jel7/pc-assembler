package by.bsu.n1jel.pc.assembler.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

@ControllerAdvice
public class BrowseAdvice {
    @ModelAttribute("searchLinks") public SearchLinks links(HttpServletRequest request) { return new SearchLinks(request); }
}
