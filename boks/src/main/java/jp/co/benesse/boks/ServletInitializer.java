package jp.co.benesse.boks;

import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;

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
public class ServletInitializer extends SpringBootServletInitializer {

    @Override
    protected SpringApplicationBuilder configure(SpringApplicationBuilder application) {
        return application.sources(BoksApplication.class);
    }

}
