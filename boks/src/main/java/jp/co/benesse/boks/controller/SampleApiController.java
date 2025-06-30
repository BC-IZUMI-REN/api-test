package jp.co.benesse.boks.controller;

import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * サンプルAPIコントローラー
 *
 * <pre>
 * 作成日：2024/04/18
 * 更新日：2024/05/09
 * </pre>
 *
 * @author ryota_ando
 * @version 1.0
 */
@RestController
public class SampleApiController {

    @GetMapping("/sample/api")
    public String sampleApi(Model model) {
        return "sample";
    }
}
