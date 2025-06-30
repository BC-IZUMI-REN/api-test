# 【処理説明書】演習問題取得API

| 更新日     | 対応者 | 内容     |
| ---------- | ------ | -------- |
| 2025/03/27 | 小野   | 新規作成 |

## 1. 概要

- 指定したラッピングコンテンツに紐づく演習問題を取得するAPI。
- ユーザーの加入しているプランに一致するコンテンツのみを返却する。

> URL: /v1/with-auth/key-questions/\{wrappingContentsId\}/exercise

## 2. インプット・アウトプット

BLS API List（swagger）の「/with-auth/key-questions/\{wrappingContentsId\}/exercise（演習問題取得API）」参照

## 3. 処理

### 3.1. API実行前の共通処理

当API実行前に共通処理が呼び出されて、inputとして下記を保持している想定

共通処理：共通顧客番号をもとにユーザ基本情報を取得する。取得できなければ処理を終了する。（エラー処理.No1）

| No  | 項目名       |
| --- | ------------ |
| 1   | ユーザーID   |
| 2   | コースコード |

### 3.2. 入力チェック

下記チェックを実施し、チェック内容に該当する項目が1件でも存在した時点で処理を終了する。
（エラー処理.No2）

#### 3.2.1. セッション項目チェック

なし

#### 3.2.2. Input項目チェック

- 必須チェック

| No  | 項目名                 |
| --- | ---------------------- |
| 1   | ラッピングコンテンツID |

- バリデーションチェック

なし

### 3.3. ラッピングコンテンツのコースコード、期限チェック

[コースコード、期限チェック](../00_共通/【処理説明書】ラッピングコンテンツ共通処理.md#2-コースコード期限チェック)を呼び出し、ユーザーのコースコードと一致するか・ラッピングコンテンツが閲覧期限内か判定する。
ロジックに渡す引数として、contentsKindにはkey-questionを指定し、その他の引数はAPIのインプットから取得する。

### 3.4. 演習問題の取得

以下のパラメータを設定し、SQLを実行する。

| No  | 設定項目           | 設定する値                        |
| :-: | :----------------- | :-------------------------------- |
|  1  | wrappingContentsId | インプット.ラッピングコンテンツID |

```sql
SELECT
    EXERCISE.ID,
    EXERCISE.TITLE,
    EXERCISE.DETAIL,
    EXERCISE.PROBLEM,
    EXERCISE.FIRST_QUESTION_IMG_NAME,
    EXERCISE.SECOND_QUESTION_IMG_NAME,
    EXERCISE.THIRD_QUESTION_IMG_NAME,
    EXERCISE.FIRST_ANSWER_IMG_NAME,
    EXERCISE.SECOND_ANSWER_IMG_NAME,
    EXERCISE.THIRD_ANSWER_IMG_NAME,
    EXERCISE.IMG_VERSION,
    W_CONTENTS.ID AS WRAPPING_CONTENTS_ID,
    M_PLAN.CODE AS [PLAN],
    MODE.MODE_CODE AS MODE
FROM M_WRAPPING_CONTENTS AS W_CONTENTS
    INNER JOIN M_KEY_QUESTION AS KEY_QUESTION ON W_CONTENTS.CONTENTS_ID = KEY_QUESTION.ID
    INNER JOIN M_EXERCISE AS EXERCISE ON EXERCISE.ID = KEY_QUESTION.EXERCISE_ID
    INNER JOIN M_PLAN_CONTENTS_ASSOCIATION AS PLAN_CONTENTS ON W_CONTENTS.ID = PLAN_CONTENTS.WRAPPING_CONTENTS_ID
    INNER JOIN M_PLAN ON PLAN_CONTENTS.PLAN_ID = M_PLAN.ID
    INNER JOIN M_CONTENT_MODE AS MODE ON PLAN_CONTENTS.MODE_ID = MODE.MODE_ID
WHERE W_CONTENTS.ID = /*[# mb:p="wrappingContentsId"]*/ 33 /*[/]*/
```

### 3.5. プランによる絞り込み

3.4.で取得した演習問題について、
[コンテンツをプランで絞り込む共通処理](../00_共通/【処理説明書】コンテンツをプランで絞り込む共通処理.md)を行い、
ユーザーの加入しているプランに合致する演習問題に絞り込む。

絞り込み結果が0件だった場合は処理を終了する。（エラー処理.No3）

※本APIでは、コンテンツをプランで絞り込む処理のインプットで渡すラッピングコンテンツIDが1件のみであるため、絞り込み後のリスト件数は0件または1件である。

### 3.6. アウトプットDTOを作成する

3.5.で絞り込んだ演習問題の情報をもとに、以下のDTOを作成する。

| No  | 階層 | 項目名             | 件数   | 型     |
| --- | ---- | ------------------ | ------ | ------ |
| 1   | 1    | 演習ID             | 1      | String |
| 1   | 1    | タイトル           | 1      | String |
| 2   | 1    | 詳細               | 1 or 0 | String |
| 3   | 1    | 設問イメージ図1    | 1 or 0 | String |
| 4   | 1    | 設問イメージ図2    | 1 or 0 | String |
| 5   | 1    | 設問イメージ図3    | 1 or 0 | String |
| 6   | 1    | 解答イメージ1      | 1 or 0 | String |
| 7   | 1    | 解答イメージ2      | 1 or 0 | String |
| 8   | 1    | 解答イメージ3      | 1 or 0 | String |
| 9   | 1    | イメージバージョン | 1 or 0 | String |
| 10  | 1    | モード             | 1      | String |

### 3.6. レスポンス結果の返却

3.5.で作成した演習問題情報を返却する。
（※）ステータスコードは「200」

## 4. エラー処理

| No  | ステータスコード | エラー種別 | メッセージ                               | 補足                                     |
| --- | ---------------- | ---------- | ---------------------------------------- | ---------------------------------------- |
| 1   | 302              | ----       | ----                                     | 認証チェックAPIを叩かず本APIを叩いた場合 |
| 2   | 400              | 2000       | パラメータエラーです。                   |                                          |
| 3   | 400              | 3007       | 対象の利用可能な演習問題が存在しません。 |                                          |
| 4   | 500              | 9999       | 想定外のエラーが発生しました。           | 上記以外の想定外のエラーの場合           |

※エラーコードの詳細については、[エラーコード定義書](/docs/00_共通/01_エラー定義/エラーコード定義書.md)参照
