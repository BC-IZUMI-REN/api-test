package jp.co.benesse.boks;

import org.mybatis.scripting.thymeleaf.SqlGenerator;
import org.mybatis.scripting.thymeleaf.SqlGeneratorConfig;
import org.mybatis.scripting.thymeleaf.processor.BindVariableRender;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

/**
 * <pre>
 * BOKSプロジェクト基底クラス
 *
 * 作成日：2024/03/06
 * 更新日：2024/03/06
 * </pre>
 *
 * @author ryota_ando
 * @version 1.0
 */
@SpringBootApplication
public class BoksApplication {

    /**
     * Spring実行メソッド（Playwrightのテスト付き）
     * 
     * @param args 引数
     */
    public static void main(String[] args) {
        SpringApplication.run(BoksApplication.class, args);
    }
}
