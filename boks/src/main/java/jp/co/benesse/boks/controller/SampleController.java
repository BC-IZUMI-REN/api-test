package jp.co.benesse.boks.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

import groovyjarjarpicocli.CommandLine.Model;

/**
 * サンプルコントローラー
 *
 * <pre>
 * 作成日：2024/04/18
 * 更新日：2024/05/09
 * </pre>
 *
 * @author ryota_ando
 * @version 1.0
 */
@Controller
public class SampleController {

    @GetMapping("/sample")
    public String sample(Model model) {
        return "sample";
    }
}
