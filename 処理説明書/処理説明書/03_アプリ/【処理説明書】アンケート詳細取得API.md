# 【処理説明書】アンケート詳細取得API

| 更新日     | 対応者 | 内容     |
| ---------- | ------ | -------- |
| 2025/02/14 | 安東   | 新規作成 |

## 1. 概要

- アンケートIDに基づき、アンケートに紐づく質問とその回答内容を取得するAPI

> URL: /v1/with-auth/delivery/surveys/\{id\}/detail

## 2. インプット・アウトプット

BLS API List（swagger）の「/with-auth/delivery/surveys/\{id\}/detail（アンケート詳細取得API）」参照

## 3. 処理

### 3.1. 入力チェック

下記チェックを実施し、チェック内容に該当する項目が1件でも存在した時点で処理を終了する。（エラー処理.No1）

|  No   | チェック対象   | チェック内容 |
| :---: | :------------- | :----------- |
|   1   | インプット\.id | 必須チェック |

### 3.2. アンケート詳細の取得

以下のパラメータを設定し、SQLを実行する。

|  No   | 設定項目 | 設定する値         |
| :---: | :------- | :----------------- |
|   1   | id       | インプット\.id     |
|   2   | userId   | インプット\.userId |

※各要素の論理名はコメントアウト（-- XXX）で示す

```sql
SELECT 
    SURVEY.ID AS SURVEY_ID,                         -- アンケートID
    SURVEY.TITLE AS SURVEY_TITLE,                   -- アンケートタイトル
    SURVEY.DESCRIPTION AS SURVEY_DESCRIPTION,       -- アンケート説明文
    QUESTION.ID AS QUESTION_ID,                     -- 質問ID
    QUESTION.TITLE AS QUESTION_TITLE,               -- 質問タイトル
    QUESTION.DESCRIPTION AS QUESTION_DESCRIPTION,   -- 質問の説明文
    QUESTION.INPUT_TYPE AS INPUT_TYPE,              -- インプットタイプ
    ANSWER.ID AS ANSWER_ID,                         -- 回答ID
    ANSWER.CONTENT AS ANSWER_CONTENT,               -- 回答内容
    CASE
        WHEN USER_ANSWER.USER_ID IS NOT NULL THEN 1
        ELSE 0
    END AS IS_ANSWERED                              -- 回答済みフラグ（0:未回答 / 1:回答済）
FROM 
    M_SURVEY AS SURVEY
INNER JOIN 
    M_QUESTION AS QUESTION
    ON SURVEY.ID = QUESTION.SURVEY_ID
INNER JOIN 
    M_QUESTION_ANSWER AS ANSWER
    ON QUESTION.ID = ANSWER.QUESTION_ID
LEFT JOIN
    T_USER_ANSWER AS USER_ANSWER
    ON USER_ANSWER.USER_ID = /*[# mb:p="userId"]*/ 1 /*[/]*/
    AND SURVEY.ID = USER_ANSWER.SURVEY_ID
    AND QUESTION.ID = USER_ANSWER.QUESTION_ID
    AND ANSWER.ID = USER_ANSWER.ANSWER_ID
WHERE 
    SURVEY.ID = /*[# mb:p="id"]*/ 1 /*[/]*/
ORDER BY 
    QUESTION.DISPLAY_ORDER ASC,
    QUESTION.ID ASC,
    ANSWER.DISPLAY_ORDER ASC,
    ANSWER.ID ASC
;
```

ただし、取得結果が0件の場合は、処理3.4に遷移する。

### 3.3. アウトプットの作成

アウトプット作成に向けて以下のDTOを準備する。

※表1：アンケート情報の詳細

| No   | 階層  | 論理名             | データ形式     | 設定する値（3.2で取得した値）                  |
| :--- | :---: | :----------------- | :------------- | :--------------------------------------------- |
| 1    |   1   | アンケートID       | int            | アンケートID                                   |
| 2    |   1   | アンケートタイトル | String         | アンケートタイトル                             |
| 3    |   1   | アンケート説明文   | String         | アンケート説明文                               |
| 4    |   1   | 質問リスト         | List\<Object\> | ※処理3.3.2～3.3.4を参照                        |
| 5    |   2   | 質問ID             | int            | 質問ID                                         |
| 6    |   2   | 質問タイトル       | String         | 質問タイトル                                   |
| 7    |   2   | インプットタイプ   | String         | インプットタイプ                               |
| 8    |   2   | 回答リスト         | List\<Object\> | ※処理3.3.3を参照                               |
| 9    |   3   | 回答ID             | int            | 回答ID                                         |
| 10   |   3   | 回答内容           | String         | 回答内容                                       |
| 11   |   3   | 選択済みフラグ     | boolean        | 回答済みフラグを変換した値（0:false / 1:true） |

#### 3.3.1. アンケート情報の初期化

3.2の取得結果から0番目の要素を取り出した後、表1のNo.1～3に値を設定する。
ただし、No.3の「アンケート説明文」に関しては、セットする値が空文字の場合、nullとする。（※）

※返却項目に表示させないようにするため

#### 3.3.2. 質問情報マップの作成

以下をキー・バリューに持つ順序保持型マップを作成する。

| key    | value                                  |
| :----- | :------------------------------------- |
| 質問ID | 質問情報（※表1のNo.5～11を要素に持つ） |

#### 3.3.3. 質問情報マップへの要素追加

3.2の取得結果に対して、以下のループ処理を行う。

1. 質問情報を準備する。
   - 質問IDをキーに指定し、マップから該当のバリューを抽出する。
   - 抽出できなかった場合は、新たに質問情報を用意し、以下の初期化を行う。
     - No.5～7 : 表1に従った値を設定
     - No.8 : 空のリストを設定
2. 回答情報（No.9以降の値）を作成する。
   - 表1に従った値を設定後、No.8の要素として追加する。
3. 以下をキー・バリューに持つ要素をマップに追加する。
   - キー：質問ID
   - バリュー：上記で作成した質問情報

#### 3.3.4. 質問リストの初期化

上記で作成したマップのバリュー（質問情報）一覧を抽出し、質問リストを作成後、No.4に値を設定する。

#### 3.3.5. アウトプットへの設定

上記で作成したアンケート情報詳細を「アウトプット.アンケート情報」に値を設定する。

### 3.4. レスポンス結果の返却

上記処理で作成したアウトプット結果に基づき、レスポンスを作成し返却する。
（ステータスコードは「200」とする。）

## 4. エラー処理

| No  | ステータスコード | エラー種別 | メッセージ             | 補足 |
| --- | ---------------- | ---------- | ---------------------- | ---- |
| 1   | 400              | 2000       | パラメータエラーです。 |      |

※エラーコードの詳細については、[エラーコード定義書](/docs/00_共通/01_エラー定義/エラーコード定義書.md)参照
