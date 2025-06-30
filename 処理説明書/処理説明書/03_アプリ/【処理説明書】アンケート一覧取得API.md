# 【処理説明書】アンケート一覧取得API

| 更新日     | 対応者 | 内容     |
| ---------- | ------ | -------- |
| 2025/02/14 | 安東   | 新規作成 |

## 1. 概要

- 企画・科目に紐づくアンケート一覧を取得するAPI
- ユーザーの回答有無に関わらず、各アンケートの回答状況が取得できる。

> URL: /v1/with-auth/delivery/surveys

## 2. インプット・アウトプット

BLS API List（swagger）の「/with-auth/delivery/surveys（アンケート一覧取得API）」参照

## 3. 処理

### 3.1. API実行前の共通処理

- 本API実行前に共通処理により、下記の値をinputとして保持している想定
- 共通処理：共通顧客番号をもとにユーザ基本情報を取得する。取得できなければ処理を終了する。（エラー処理.No1）

|  No   | 項目名       |
| :---: | :----------- |
|   1   | ユーザーID   |
|   2   | コースコード |

### 3.2. アンケート一覧の取得

以下のパラメータを設定し、SQLを実行する。

|  No   | 設定項目   | 設定する値                        |
| :---: | :--------- | :-------------------------------- |
|   1   | systemDate | 業務日付（yyyyMMdd HH:mm:ss形式） |
|   2   | userId     | 3.1で取得したユーザーID           |
|   3   | courseCode | 3.1で取得したコースコード         |

※各要素の論理名はコメントアウト（-- XXX）で示す

```sql
SELECT 
    PRJ.ID AS PROJECT_ID,                       -- 企画ID    
    PRJ.TITLE AS PROJECT_TITLE,                 -- 企画タイトル              
    PRJ_SUB.ATTRIBUTE_CODE,                     -- 属性コードコード 
    PRJ_SUB.ATTRIBUTE_KIND,                     -- 属性種別コード  
    S_ATTR.NAME AS SUBJECT_NAME,                -- 科目名
    SURVEY.ID AS SURVEY_ID,                     -- アンケートID   
    CASE
        WHEN USER_ANSWER.USER_ID IS NOT NULL THEN 1
        ELSE 0
    END AS IS_ANSWERED                          -- 回答済みフラグ（0:未回答 / 1:回答済）
FROM 
    M_PROJECT AS PRJ
INNER JOIN 
    M_PROJECT_SUBJECT_ASSOCIATION AS PRJ_SUB
    ON PRJ_SUB.IS_DELETED = 0 AND PRJ.ID = PRJ_SUB.PROJECT_ID
INNER JOIN
    M_STATIC_ATTRIBUTE AS S_ATTR
    ON PRJ_SUB.ATTRIBUTE_CODE = S_ATTR.CODE AND PRJ_SUB.ATTRIBUTE_KIND = S_ATTR.ATTRIBUTE_KIND
INNER JOIN
    M_SURVEY AS SURVEY
    ON PRJ_SUB.ID = SURVEY.PRJ_SUB_ID
LEFT JOIN 
    (
        SELECT DISTINCT USER_ID, SURVEY_ID
        FROM T_USER_ANSWER
        WHERE USER_ID = /*[# mb:p="userId"]*/ 1 /*[/]*/
    ) AS USER_ANSWER
    ON SURVEY.ID = USER_ANSWER.SURVEY_ID
WHERE
    PRJ.COURSE_CODE = /*[# mb:p="courseCode"]*/ 'route' /*[/]*/
    AND PRJ.DISPLAY_START_DATE <= /*[# mb:p="systemDate"]*/ '2025/02/01 00:00:00' /*[/]*/
    AND (
        PRJ.DISPLAY_END_DATE IS NULL 
        OR PRJ.DISPLAY_END_DATE >= /*[# mb:p="systemDate"]*/ '2025/02/01 00:00:00' /*[/]*/
    )
ORDER BY
    PRJ.DISPLAY_ORDER ASC,
    PRJ.ID ASC,
    S_ATTR.DISPLAY_ORDER ASC,
    S_ATTR.NAME ASC
;
```

### 3.3. アウトプットの作成

3.2で取得した結果をAPIのアウトプット形式に加工する。

#### 3.3.1. 企画情報マップの作成

以下をキー・バリューに持つ順序保持型マップを作成する。

| key    | value                        |
| :----- | :--------------------------- |
| 企画ID | 企画情報（※下記の表1を参照） |

※表1：企画情報の詳細

| No   | 階層  | 論理名             | データ形式         | 設定する値（3.2で取得した値）                  |
| :--- | :---: | :----------------- | :----------------- | :--------------------------------------------- |
| 1    |   1   | 企画ID             | int                | 企画ID                                         |
| 2    |   1   | 企画タイトル       | String             | 企画タイトル                                   |
| 3    |   1   | 科目リスト         | List\<SubjectDto\> | ※処理3.3.2～3.3.3を参照                        |
| 4    |   2   | 科目属性コード     | String             | 科目の属性コード                               |
| 5    |   2   | 科目属性種別コード | String             | 科目の属性種別コード                           |
| 6    |   2   | 科目名             | String             | 科目名                                         |
| 7    |   2   | アンケート情報     | SurveyDto          | ※処理3.3.2を参照                               |
| 8    |   3   | アンケートID       | int                | アンケートID                                   |
| 9    |   3   | アンケート回答状況 | boolean            | 回答済みフラグを変換した値（0:false / 1:true） |

#### 3.3.2. 企画情報マップへの要素追加

3.2の取得結果に対して、以下のループ処理を行う。

1. 企画情報を準備する。
   - 企画IDをキーに指定し、マップから該当のバリューを抽出する。
   - 抽出できなかった場合は、新たに企画情報を用意し、以下の初期化を行う。
     - No.1, 2 : 表1に従った値を設定
     - No.3 : 空のリストを設定
2. 科目情報（No.4以降の値）を作成する。
   - 表1に従った値を設定後、No.3の要素として追加する。
3. 以下をキー・バリューに持つ要素をマップに追加する。
   - キー：企画ID
   - バリュー：上記で作成した企画情報

#### 3.3.3. アウトプットへの設定

上記で作成したマップのバリュー（企画情報）一覧をもとに企画情報リストを作成後、「アウトプット.企画一覧」に値を設定する。

### 3.4. レスポンス結果の返却

上記処理で作成したアウトプット結果に基づき、レスポンスを作成し返却する。
（ステータスコードは「200」とする。）

## 4. エラー処理

| No  | ステータスコード | エラー種別 | メッセージ                     | 補足 |
| --- | ---------------- | ---------- | ------------------------------ | ---- |
| 1   | 400              | 3007       | 対象の\{DB名\}が存在しません。 |      |

※エラーコードの詳細については、[エラーコード定義書](/docs/00_共通/01_エラー定義/エラーコード定義書.md)参照
