package kr.ac.unilife.web;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import kr.ac.unilife.service.SourceLibrary;
import kr.ac.unilife.service.Views;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@Controller
public class SourceController {
    private final SourceLibrary library;
    public SourceController(SourceLibrary library) { this.library=library; }
    @GetMapping("/source") String source(@RequestParam(defaultValue="") String q,@RequestParam(required=false) String file,Model model) {
        if(q.length()>100||file!=null&&file.length()>500)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"검색어나 파일 경로가 너무 깁니다.");
        var matches=library.search(q);
        SourceLibrary.SourceFile selected=file==null?matches.stream().filter(f->f.path().endsWith("/UniversityLifeApplication.java")).findFirst().orElse(matches.isEmpty()?null:matches.getFirst())
            :library.find(file).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"배포된 소스에서 파일을 찾을 수 없습니다."));
        model.addAttribute("pageTitle","사이트 코드");model.addAttribute("query",q);model.addAttribute("sourceCount",library.size());model.addAttribute("matchCount",matches.size());
        model.addAttribute("files",matches.stream().map(f->Views.map("path",f.path(),"language",f.language(),"url","/source?file="+encode(f.path())+"&q="+encode(q),"selected",selected!=null&&selected.path().equals(f.path()))).toList());
        model.addAttribute("hasFiles",!matches.isEmpty());
        if(selected!=null)model.addAttribute("source",Views.map("path",selected.path(),"content",selected.content(),"language",selected.language(),"lines",selected.lines(),"bytes",selected.bytes(),"redacted",selected.redacted()));
        return "source";
    }
    private static String encode(String value) { return URLEncoder.encode(value,StandardCharsets.UTF_8); }
}
