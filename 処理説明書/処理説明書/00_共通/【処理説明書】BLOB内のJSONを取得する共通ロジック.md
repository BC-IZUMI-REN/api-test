# 【処理説明書】BLOBのシリーズ内コンテンツ情報のJSONを取得する共通ロジック

## 1. 目次

BLOB上に取得対象となるJSONが配置されている。これを取得する共通ロジックを記述する。なおBLOBへの接続にはアカウント要件側から頂いた資産を利用する。

## 2. シリーズ内コンテンツ情報を取得するロジック

### 2.1 概要

シリーズ内コンテンツ情報を取得する

### 2.2インプット・アウトプット

### 2.2.1 インプット

シリーズID

### 2.2.2 アウトプット

JSONからパースしたDto

BLOBに配置するJSON

``` json
{
  "keyQuestions": [
    {
      "wrappingContentsId": 540001,
      "priority": 1,
      "contentsType":"key_question",
      "startDisplayDate": "2024/04/01 00:00:00",
      "endDisplayDate": "2025/04/01 00:00:00",
      "courseCode": "route",
      "tagList": [
        {
          "tagCode": "E00",
          "tagName": "英語"
        }
      ],
      "keyQuestionId": "COT03_XX01E000001",
      "keyQuestionTitle": "基本品詞の役割がわかる",
      "keyQuestionDetail": "詳細：基本品詞の役割がわかる",
      "exerciseId": "EX03_XX01E000020",
      "selfTalkId": "SE_XX01E000020",
      "hasRecommendContents": true,
      "keyQuestionThumbnailFileName": "COT03_XX01E000020_s.png",
      "keyQuestionThumbnailFileVersion": "1.0",
      "planMode": {
        "A01": "USABLE",
        "A02": "MUSTPAY",
        "A05": "TRIAL"
      },
      "externalServiceCode": "obunsha"
    }
  ],
  "books": [
    {
      "wrappingContentsId": 540002,
      "priority": 2,
      "contentsType":"book",
      "startDisplayDate": "2024/04/01 00:00:00",
      "endDisplayDate": "2025/04/01 00:00:00",
      "courseCode": "route",
      "tagList": [
        {
          "tagCode": "E00",
          "tagName": "英語"
        }
      ],
      "bookId": "COT01_XX01E000008",
      "bookMainTitle": "古漢文法確認事典",
      "bookSubTitle": "古漢文法確認事典_01",
      "bookMainTitleKana": "こかんぶんぽうかくにんじてん",
      "bookSubTitleKana": "こかんぶんぽうかくにんじてん_01",
      "author": "ベネッセタロウ",
      "publisher": "ベネッセ出版",
      "authorKana": "べねっせたろう",
      "publisherKana": "べねっせしゅっぱん",
      "bookDetail": "先輩がつまずきやすい×入試につながるポイントを中心に、あやふやな理解をクリアにして、応用問題で使いこなせる力に引き上げる1冊。標準的な学習時期は高校1年生。",
      "pageNum": 1,
      "bookFileName": "COT01_XX01E000008.epub",
      "bookFileVersion": "1.0",
      "bookFileType": "epub",
      "bookThumbnailImgName": "COT01_XX01E000008_s.png",
      "bookThumbnailImgVersion": "1.0",
      "planMode": {
        "A01": "USABLE",
        "A02": "MUSTPAY",
        "A05": "TRIAL"
      },
      "externalServiceCode": "obunsha"
    }
  ],
  "videos": [
    {
      "wrappingContentsId": 540003,
      "priority": 3,
      "contentsType":"video",
      "startDisplayDate": "2024/04/01 00:00:00",
      "endDisplayDate": "2025/04/01 00:00:00",
      "courseCode": "route",
      "tagList": [
        {
          "tagCode": "E00",
          "tagName": "英語"
        }
      ],
      "videoId": "COT02_XX01E000001",
      "videoMainTitle": "5文型がわかる",
      "videoSubTitle": "5文型がわかる_01",
      "videoMainTitleKana": "ごぶんけいがわかる",
      "videoSubTitleKana": "ごぶんけいがわかる_01",
      "uuid": "6e7c7a6b-ae53-4372-a1b8-1a6df141afa4",
      "uuidVersion": "1.0",
      "videoThumbnailImgName": "COT02_XX01E000005_s.png",
      "videoThumbnailImgVersion": "1.0",
      "durationSec": 1,
      "videoDetail": "英語教材に沿って動画でわかりやすく単元解説！倍速・スキップ機能つき。画面右上の「内容」ボタンから見たいところに飛べます。※教材誌面の中で重要なポイントに絞って解説をしています。",
      "planMode": {
        "A01": "USABLE",
        "A02": "MUSTPAY",
        "A05": "TRIAL"
      },
      "externalServiceCode": "obunsha"
    }
  ],
  "series": [
    {
      "wrappingContentsId": 540004,
      "priority": 4,
      "contentsType":"series",
      "startDisplayDate": "2024/04/01 00:00:00",
      "endDisplayDate": "2025/04/01 00:00:00",
      "courseCode": "route",
      "tagList": [
        {
          "tagCode": "E00",
          "tagName": "英語"
        }
      ],
      "seriesId": "RECO_XX010001",
      "seriesTitle": "数学文系入試基礎",
      "seriesDetail": "詳細：数学文系入試基礎",
      "subjectTopFlag": true,
      "seriesThumbnailImgName": "COT02_XX01E000005_s.png",
      "seriesThumbnailImgVersion": "1.0",
      "learningSetImgName": "learningSetImgName.png",
      "planMode": {
        "A01": "USABLE",
        "A02": "MUSTPAY",
        "A05": "TRIAL"
      },
      "externalServiceCode": "obunsha",
      "seriesElement": { // 以下シリーズ内のコンテンツ情報が出力される。フォーマットは上記各コンテンツと同様。
          "keyQuestions":[...],
          "books": [...],
          "videos": [...],
          "series": [
              ...,
              "seriesElement": {...} // seriesElement内のシリーズにもseriesElementが存在しうる。
          ]
      }
    }
  ]
}
```

### 2.3 処理

#### 2.3.1 BLOBにアクセスしJSONの内容を文字列として取得する

まず、external/common/constants/BlobContainerEnumに接続したいコンテナ名を追加する

``` java
public enum BlobContainerEnum {

    /** 外部連携用 */
    EXTERNAL("external"),

    /** 新規追加したコンテナ名 */
    APP("series-contents");

    /** コンテナ名 */
    private String containerName;

}
```

次に下記メソッド(external/common/manager/BlobStorageManager)を用いてBLOBにアクセスしJSONの内容を文字列として取得する

``` java
    /**
     * 指定したファイルの中身を取得するメソッド
     *
     * @param blobEnum コンテナEnum
     * @param blobPath ファイルパス
     * @return ファイルの中身
     * @throws ExpectedException
     */
    public String getFileContent(BlobContainerEnum blobEnum, String blobPath) throws ExpectedException {

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(getInputStream(blobEnum, blobPath), StandardCharsets.UTF_8))) {

            // ファイルの内容を文字列として取得
            return reader.lines().collect(Collectors.joining(System.lineSeparator()));

        } catch (ExpectedException e) {
            throw e;
        } catch (Exception e) {
            LOGGER.error(MessageFormat.format("ファイル「{0}」から文字列を抽出する処理に失敗しました。", blobPath), e);
            throw new ExpectedException(Errors.BLOB_ERROR);
        }
    }
```

#### 2.3.2 取得した文字列をDtoに変換する

《2.3.1 BLOBにアクセスしJSONの内容を文字列として取得する》で取得した文字列を下記のメソッドで対応するDtoに保存する

メソッド

``` java
    private SeriesContentsDto parseJsonToObject(String json)
            throws ExpectedException {
        try {
            return objectMapper.readValue(json, SeriesContentsDto.class);
        } catch (Exception e) {
            throw new ExpectedException(Errors.JSON_PARSE_ERROR);
        }
    }
```

Dto

``` java
public class SeriesContentsDto {
    private List<KeyQuestionsWithinSeriesDto> keyQuestions;
    private List<BooksWithinSeriesDto> books;
    private List<VideosWithinSeriesDto> videos;
    private List<SeriesWithinSeriesDto> series;
}

public class BaseSeriesContentsDto extends BaseContentsSummaryDto {
    private int priority;
    private String contentsType;
    private LocalDateTime startDisplayDate;
    private LocalDateTime endDisplayDate;
    private String courseCode;,
    private List<TagDto> tagList;
}

public class BaseContentsSummaryDto extends PlanModeDto {
    private Boolean isFavorite;
}

public class PlanModeDto {
    private Long wrappingContentsId;
    private Map<String, String> planMode;
    private String externalServiceCode;
}

// 既存で存在
public class TagDto {
    private String tagCode;
    private String tagName;
    private int tagPriority;
}

public class KeyQuestionsWithinSeriesDto extends BaseSeriesContentsOutputDto {
    private String keyQuestionId;
    private String keyQuestionTitle;
    private String keyQuestionDetail;
    private String exerciseId;
    private String selfTalkId;
    private boolean hasRecommendContents;
    private String keyQuestionThumbnailFileName;
    private String keyQuestionThumbnailFileVersion;
}

public class BaseSeriesContentsOutputDto extends BaseContentsSummaryDto {
    private int priority;
    private String contentsType;
    private LocalDateTime startDisplayDate;
    private LocalDateTime endDisplayDate;
    private String courseCode;,
    private List<TagDto> tagList;
    private String mode;
}

public class BooksWithinSeriesDto extends BaseSeriesContentsDto {
    private String bookId;
    private String bookMainTitle;
    private String bookSubTitle;
    private String bookMainTitleKana;
    private String bookSubTitleKana;
    private String author;
    private String publisher;
    private String authorKana;
    private String publisherKana;
    private String bookDetail;
    private int pageNum;
    private String bookFileName;
    private String bookFileVersion;
    private String bookFileType;
    private String bookThumbnailImgName;
    private String bookThumbnailImgVersion;
}

public class VideosWithinSeriesDto extends BaseSeriesContentsDto {
    private String videoId;
    private String videoMainTitle;
    private String videoSubTitle;
    private String videoMainTitleKana;
    private String videoSubTitleKana;
    private String uuid;
    private String uuidVersion;
    private String videoThumbnailImgName;
    private String videoThumbnailImgVersion;
    private int durationSec;
    private String videoDetail;
}

public class SeriesWithinSeriesDto extends BaseSeriesContentsOutputDto {
    private String seriesId;
    private String seriesTitle;
    private String seriesDetail;
    private boolean subjectTopFlag;
    private String seriesThumbnailImgName;
    private String seriesThumbnailImgVersion;
    private String learningSetImgName;
    private SeriesContentsDto seriesElement;
}
```

### 2.4 エラー処理

| No  | ステータスコード | メッセージ |
| --- | ---------------  | ---------- |
| 1   | 500              | BLOBからのファイル取得に失敗しました。|
| 2   | 400              | オブジェクトへのパースに失敗しました。|
