# 【テストケース】BLOB内のJSONを取得する共通ロジック

## 1. テスト対象

### 1.1 対象機能
- BLOBのシリーズ内コンテンツ情報のJSONを取得する共通ロジック

### 1.2 対象メソッド
- `getFileContent(BlobContainerEnum blobEnum, String blobPath)`
- `parseJsonToObject(String json)`

### 1.3 テストクラス構成
```
src/test/java/
├── external/common/manager/BlobStorageManagerTest.java
└── external/common/service/SeriesContentsServiceTest.java
```

## 2. 正常系テスト

### TC-BLOB-001 基本的なJSON取得とパース（最小構成）
**分類**: 正常系  
**テストケース名**: 正常系_JSON取得_最小構成データ

**前提条件**:
- BLOB上に有効なJSONファイルが存在
- コンテナ「series-contents」へのアクセス権限あり
- JSONは最小限の必須項目のみ含む

**テストデータ**:
```json
{
  "keyQuestions": [],
  "books": [],
  "videos": [],
  "series": []
}
```

**インプット**:
- blobEnum: `BlobContainerEnum.APP`
- blobPath: `"test/series_001.json"`

**実行手順**:
1. BLOB上にテスト用JSONファイルを配置
2. `getFileContent`メソッドを呼び出し
3. 取得した文字列を`parseJsonToObject`でパース

**期待結果**:
- HTTPステータス: 成功
- 戻り値: `SeriesContentsDto`オブジェクト
- 各リストが空の状態で正常にパース完了

---

### TC-BLOB-002 全項目設定されたJSON取得とパース（フル構成）
**分類**: 正常系  
**テストケース名**: 正常系_JSON取得_全項目設定

**前提条件**:
- BLOB上に全項目が設定されたJSONファイルが存在
- 各コンテンツタイプ（keyQuestions, books, videos, series）がそれぞれ複数件含まれる

**テストデータ**:
```json
{
  "keyQuestions": [
    {
      "wrappingContentsId": 540001,
      "priority": 1,
      "contentsType": "key_question",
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
      "contentsType": "book",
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
      "contentsType": "video",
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
      "contentsType": "series",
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
      "seriesElement": {
        "keyQuestions": [],
        "books": [],
        "videos": [],
        "series": []
      }
    }
  ]
}
```

**インプット**:
- blobEnum: `BlobContainerEnum.APP`
- blobPath: `"test/series_full.json"`

**期待結果**:
- HTTPステータス: 成功
- 戻り値: `SeriesContentsDto`オブジェクト
- 全項目が正常にマッピングされること
- ネストしたSeriesElementも正常にパースされること

---

### TC-BLOB-003 ネストしたシリーズ構造のJSON取得
**分類**: 正常系  
**テストケース名**: 正常系_JSON取得_多階層ネスト構造

**前提条件**:
- seriesElement内にさらにseriesが含まれる多階層構造のJSONが存在

**テストデータ**:
```json
{
  "keyQuestions": [],
  "books": [],
  "videos": [],
  "series": [
    {
      "wrappingContentsId": 540004,
      "priority": 1,
      "contentsType": "series",
      "seriesId": "PARENT_SERIES_001",
      "seriesTitle": "親シリーズ",
      "seriesElement": {
        "keyQuestions": [],
        "books": [],
        "videos": [],
        "series": [
          {
            "wrappingContentsId": 540005,
            "priority": 1,
            "contentsType": "series",
            "seriesId": "CHILD_SERIES_001",
            "seriesTitle": "子シリーズ",
            "seriesElement": {
              "keyQuestions": [],
              "books": [],
              "videos": [],
              "series": []
            }
          }
        ]
      }
    }
  ]
}
```

**期待結果**:
- 多階層のネスト構造が正常にパースされること
- 各階層のseriesElementが適切にマッピングされること

---

## 3. バリデーションテスト

### TC-BLOB-004 不正なファイルパス指定
**分類**: バリデーション  
**テストケース名**: バリデーション_不正ファイルパス_NULL値

**前提条件**:
- BLOB接続は正常

**インプット**:
- blobEnum: `BlobContainerEnum.APP`
- blobPath: `null`

**期待結果**:
- 例外: `ExpectedException`
- エラーコード: `Errors.BLOB_ERROR`
- ステータスコード: 500
- メッセージ: "BLOBからのファイル取得に失敗しました。"

---

### TC-BLOB-005 不正なファイルパス指定（空文字）
**分類**: バリデーション  
**テストケース名**: バリデーション_不正ファイルパス_空文字

**インプット**:
- blobEnum: `BlobContainerEnum.APP`
- blobPath: `""`

**期待結果**:
- 例外: `ExpectedException`
- エラーコード: `Errors.BLOB_ERROR`
- ステータスコード: 500

---

### TC-BLOB-006 不正なBlobContainerEnum指定
**分類**: バリデーション  
**テストケース名**: バリデーション_不正コンテナ_NULL値

**インプット**:
- blobEnum: `null`
- blobPath: `"test/series_001.json"`

**期待結果**:
- 例外: `ExpectedException`
- エラーコード: `Errors.BLOB_ERROR`
- ステータスコード: 500

---

## 4. 異常系テスト - BLOB外部サービス呼び出し

### TC-BLOB-007 存在しないファイルの取得
**分類**: 異常系-外部サービス  
**テストケース名**: 異常系_BLOB_ファイル存在なし

**前提条件**:
- BLOB接続は正常
- 指定したファイルが存在しない

**インプット**:
- blobEnum: `BlobContainerEnum.APP`
- blobPath: `"not_exist/series_999.json"`

**期待結果**:
- 例外: `ExpectedException`
- エラーコード: `Errors.BLOB_ERROR`
- ステータスコード: 500
- メッセージ: "BLOBからのファイル取得に失敗しました。"

---

### TC-BLOB-008 BLOB接続エラー
**分類**: 異常系-外部サービス  
**テストケース名**: 異常系_BLOB_接続エラー

**前提条件**:
- BLOB接続情報が不正（認証情報が無効など）

**インプット**:
- blobEnum: `BlobContainerEnum.APP`
- blobPath: `"test/series_001.json"`

**期待結果**:
- 例外: `ExpectedException`
- エラーコード: `Errors.BLOB_ERROR`
- ステータスコード: 500

---

### TC-BLOB-009 BLOBタイムアウト
**分類**: 異常系-外部サービス  
**テストケース名**: 異常系_BLOB_タイムアウト

**前提条件**:
- BLOBからのレスポンスがタイムアウト時間を超過

**期待結果**:
- 例外: `ExpectedException`
- エラーコード: `Errors.BLOB_ERROR`
- ステータスコード: 500

---

### TC-BLOB-010 存在しないコンテナへのアクセス
**分類**: 異常系-外部サービス  
**テストケース名**: 異常系_BLOB_コンテナ存在なし

**前提条件**:
- 指定したコンテナが存在しない

**インプット**:
- blobEnum: 存在しないコンテナ名
- blobPath: `"test/series_001.json"`

**期待結果**:
- 例外: `ExpectedException`
- エラーコード: `Errors.BLOB_ERROR`
- ステータスコード: 500

---

### TC-BLOB-011 BLOBアクセス権限なし
**分類**: 異常系-外部サービス  
**テストケース名**: 異常系_BLOB_権限不足

**前提条件**:
- 指定したコンテナ・ファイルへのアクセス権限が不足

**期待結果**:
- 例外: `ExpectedException`
- エラーコード: `Errors.BLOB_ERROR`
- ステータスコード: 500

---

## 5. 異常系テスト - JSONパース

### TC-BLOB-012 不正なJSONフォーマット（構文エラー）
**分類**: 異常系-JSONパース  
**テストケース名**: 異常系_JSONパース_構文エラー

**前提条件**:
- BLOB上に構文エラーのあるJSONファイルが存在

**テストデータ**:
```json
{
  "keyQuestions": [
    {
      "wrappingContentsId": 540001,
      "priority": 1,
      "contentsType": "key_question"
      // カンマ忘れによる構文エラー
      "startDisplayDate": "2024/04/01 00:00:00"
    }
  ]
  // 閉じ括弧忘れ
```

**インプット**:
- JSON文字列: 上記不正JSONの文字列

**期待結果**:
- 例外: `ExpectedException`
- エラーコード: `Errors.JSON_PARSE_ERROR`
- ステータスコード: 400
- メッセージ: "オブジェクトへのパースに失敗しました。"

---

### TC-BLOB-013 不正なJSONフォーマット（データ型不正）
**分類**: 異常系-JSONパース  
**テストケース名**: 異常系_JSONパース_データ型不正

**テストデータ**:
```json
{
  "keyQuestions": [
    {
      "wrappingContentsId": "文字列（本来は数値）",
      "priority": "文字列（本来は数値）",
      "startDisplayDate": "不正な日付形式",
      "hasRecommendContents": "文字列（本来はブール）"
    }
  ],
  "books": [],
  "videos": [],
  "series": []
}
```

**期待結果**:
- 例外: `ExpectedException`
- エラーコード: `Errors.JSON_PARSE_ERROR`
- ステータスコード: 400

---

### TC-BLOB-014 空のJSONファイル
**分類**: 異常系-JSONパース  
**テストケース名**: 異常系_JSONパース_空ファイル

**テストデータ**:
```
（空ファイル）
```

**期待結果**:
- 例外: `ExpectedException`
- エラーコード: `Errors.JSON_PARSE_ERROR`
- ステータスコード: 400

---

### TC-BLOB-015 必須項目不足のJSON
**分類**: 異常系-JSONパース  
**テストケース名**: 異常系_JSONパース_必須項目不足

**テストデータ**:
```json
{
  "keyQuestions": [
    {
      // wrappingContentsId が不足
      "priority": 1,
      "contentsType": "key_question"
    }
  ]
}
```

**期待結果**:
- 例外: `ExpectedException`
- エラーコード: `Errors.JSON_PARSE_ERROR`
- ステータスコード: 400

---

### TC-BLOB-016 配列型項目に単一値設定
**分類**: 異常系-JSONパース  
**テストケース名**: 異常系_JSONパース_配列型不正

**テストデータ**:
```json
{
  "keyQuestions": {
    // 配列ではなくオブジェクト
    "wrappingContentsId": 540001,
    "priority": 1
  },
  "books": "文字列", // 配列ではなく文字列
  "videos": [],
  "series": []
}
```

**期待結果**:
- 例外: `ExpectedException`
- エラーコード: `Errors.JSON_PARSE_ERROR`
- ステータスコード: 400

---

## 6. 境界値テスト

### TC-BLOB-017 大容量JSONファイル
**分類**: 境界値  
**テストケース名**: 境界値_大容量JSON_10MB

**前提条件**:
- 10MB程度の大容量JSONファイル（大量のコンテンツデータを含む）

**期待結果**:
- メモリ使用量が適切な範囲内であること
- タイムアウトが発生しないこと
- 正常にパースが完了すること

---

### TC-BLOB-018 文字列長上限値
**分類**: 境界値  
**テストケース名**: 境界値_文字列長_上限値

**テストデータ**:
```json
{
  "keyQuestions": [
    {
      "wrappingContentsId": 540001,
      "keyQuestionTitle": "aaaaa...（上限文字数）",
      "keyQuestionDetail": "bbbbb...（上限文字数）"
    }
  ]
}
```

**期待結果**:
- 上限値の文字列が正常にパースされること

---

### TC-BLOB-019 配列要素数上限
**分類**: 境界値  
**テストケース名**: 境界値_配列要素数_上限値

**テストデータ**:
- keyQuestions, books, videos, seriesがそれぞれ1000件ずつ含まれるJSON

**期待結果**:
- 大量の配列要素が正常にパースされること
- メモリ使用量が適切であること

---

## 7. 文字コード・特殊文字テスト

### TC-BLOB-020 日本語文字列
**分類**: 文字コード  
**テストケース名**: 文字コード_日本語_ひらがな・カタカナ・漢字

**テストデータ**:
```json
{
  "keyQuestions": [
    {
      "wrappingContentsId": 540001,
      "keyQuestionTitle": "ひらがな：あいうえお",
      "keyQuestionDetail": "カタカナ：アイウエオ、漢字：日本語文字列テスト"
    }
  ]
}
```

**期待結果**:
- 日本語文字列が正常にパースされること
- 文字化けが発生しないこと

---

### TC-BLOB-021 特殊文字・制御文字
**分類**: 文字コード  
**テストケース名**: 文字コード_特殊文字_制御文字

**テストデータ**:
```json
{
  "keyQuestions": [
    {
      "wrappingContentsId": 540001,
      "keyQuestionTitle": "特殊文字：!@#$%^&*()_+-=[]{}|;':\",./<>?",
      "keyQuestionDetail": "改行\n文字\tタブ文字含む"
    }
  ]
}
```

**期待結果**:
- 特殊文字が正常にパースされること
- 制御文字が適切に処理されること

---

## 8. 同時実行テスト

### TC-BLOB-022 同時実行
**分類**: 同時実行  
**テストケース名**: 同時実行_複数スレッド_同一ファイル

**前提条件**:
- 複数のスレッドから同時に同一のJSONファイルにアクセス

**実行手順**:
1. 10個のスレッドで同時に同じJSONファイルを取得
2. 各スレッドでパース処理を実行

**期待結果**:
- 全スレッドで正常にJSON取得・パース完了
- 競合状態やデッドロックが発生しないこと
- データの整合性が保たれること

---

### TC-BLOB-023 同時実行
**分類**: 同時実行  
**テストケース名**: 同時実行_複数スレッド_異なるファイル

**前提条件**:
- 複数のスレッドから同時に異なるJSONファイルにアクセス

**期待結果**:
- 全スレッドで正常にJSON取得・パース完了
- BLOB接続プールが適切に動作すること

---

## 9. テストデータ準備・クリーンアップ

### 9.1 事前準備処理
```java
@BeforeEach
void setUp() {
    // BLOBテストコンテナの準備
    // テスト用JSONファイルの配置
    // モックオブジェクトの初期化
}
```

### 9.2 事後処理
```java
@AfterEach
void tearDown() {
    // BLOBテストファイルの削除
    // モックオブジェクトのリセット
}
```

### 9.3 テスト用JSONファイル配置先
```
blob-container: series-contents
├── test/
│   ├── series_001.json          # 最小構成
│   ├── series_full.json         # 全項目設定
│   ├── series_nested.json       # ネスト構造
│   ├── series_large.json        # 大容量データ
│   ├── series_invalid.json      # 不正なJSON
│   └── series_japanese.json     # 日本語文字列
```

## 10. モック・スタブ設定

### 10.1 BlobStorageManager モック
```java
@MockBean
private BlobStorageManager blobStorageManager;

// 正常系
when(blobStorageManager.getFileContent(any(), any()))
    .thenReturn("正常なJSON文字列");

// 異常系 - BLOB エラー
when(blobStorageManager.getFileContent(any(), eq("not_exist/series_999.json")))
    .thenThrow(new ExpectedException(Errors.BLOB_ERROR));

// 異常系 - タイムアウト
when(blobStorageManager.getFileContent(any(), eq("timeout/series.json")))
    .thenThrow(new ExpectedException(Errors.BLOB_ERROR));
```

### 10.2 ObjectMapper モック
```java
@MockBean
private ObjectMapper objectMapper;

// 正常系
when(objectMapper.readValue(anyString(), eq(SeriesContentsDto.class)))
    .thenReturn(new SeriesContentsDto());

// 異常系 - パースエラー
when(objectMapper.readValue(eq("不正なJSON"), eq(SeriesContentsDto.class)))
    .thenThrow(new JsonProcessingException("Parse error"));
```

---

## 11. テスト実行環境

### 11.1 必要な設定
- Azure Blob Storage接続文字列（テスト環境用）
- テスト用コンテナの作成権限
- JUnit 5
- Mockito
- Spring Boot Test

### 11.2 CI/CD でのテスト実行
- ユニットテスト: モックを使用した高速テスト
- 結合テスト: 実際のBLOBストレージを使用したテスト
- テストデータの自動セットアップ・クリーンアップ