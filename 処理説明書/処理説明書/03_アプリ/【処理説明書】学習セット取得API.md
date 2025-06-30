# 【処理説明書】学習セット取得API

## 1. 概要

本APIは、教科TOP画面のためにユーザーに紐づいた属性をもつシリーズを取得するAPIである。

## 2. インプット・アウトプット

BLS API List（swagger）の「/with-auth/subject-top/learning_sets（学習セット取得API）」参照

## 3. 処理

### 3.1 ユーザー属性情報テーブルから、検索条件となる属性情報を取得する

セッションにあるユーザーIDをもとに、以下のSQLを実行しユーザーに紐づく属性を取得する

``` sql
SELECT S_ATTRIBUTE_KIND.ATTRIBUTE_KIND, USER_ATTRIBUTE.ATTRIBUTE_CODE
FROM M_STATIC_ATTRIBUTE_KIND AS S_ATTRIBUTE_KIND
  LEFT OUTER JOIN T_USER_ATTRIBUTE AS USER_ATTRIBUTE
  ON USER_ATTRIBUTE.ATTRIBUTE_KIND = S_ATTRIBUTE_KIND.CODE
WHERE
  USER_ATTRIBUTE.USER_ID = /** 《インプット.userId》 */
  AND USER_ATTRIBUTE.ATTRIBUTE_KIND IN (/** 《インプット.attributeKindCodes */);
```

取得した情報は下記のように、属性種類コードをキー、属性コードをバリューとして保存する

``` java
Map<String, String>
```

取得結果が空の場合は処理を終了する（エラー処理No1）

### 3.2 シリーズと紐づく属性に関するキャッシュを取得する

シリーズキャッシュ取得Logicを実行する

### 3.3 キャッシュから、検索条件の属性の部分集合となるコンテンツ情報を取得する

《3.2 シリーズと紐づく属性に関するキャッシュを取得する》で取得したキャッシュ情報をもとに、下記の順番で検索対象となるシリーズの情報を取得する

#### 3.3.1 条件に当てはまるキャッシュ情報のリストを取得する

下記に該当するシリーズ情報を取得し、リストとして保存する

- コースコードが一致しているもの
- 教科TOP表示フラグがtrueのもの
- 属性種類：レベルが紐づいているもの
- インプットの、科目の属性種類コードと属性コードの組み合わせで科目情報が紐づいているもの

取得手順は下記の通りである

1. 対象のキャッシュ情報を保存する空のリストを作成する
2. キャッシュ情報のリストをもとにループをまわす
3. コースコードが一致する場合、次の処理に進む
4. シリーズの教科TOP表示フラグがtrueの場合、次の処理に進む
5. シリーズの属性情報が入ったMapの中に、レベルの属性がある場合、次の処理に進む
6. インプットの、科目の属性種類コードと属性コードの組み合わせで科目情報が紐づいている場合、次の処理に進む
7. 1で作成したリストに要素を追加し、次の要素へ進む

#### 3.3.2 外部サービスのシリーズをユーザーの受講状況で絞り込む

[外部サービスコンテンツの表示可否を判定する共通処理](../00_共通/【処理説明書】外部サービスコンテンツの表示可否を判定する共通処理.md)を呼び出し、  
《3.3.1 条件に当てはまるキャッシュ情報のリストを取得する》で絞り込んだキャッシュ内シリーズの情報を表示可能なもののみに絞り込む。

#### 3.3.3 属性種類コード、属性コードが検索対象、もしくはnullであるモノに絞り込む

シリーズに紐づく属性が、《3.1 ユーザー属性情報テーブルから、検索条件となる属性情報を取得する》で取得した属性情報の部分集合にあたるものを下記手順で取得する

取得情報

- ラッピングコンテンツID
- シリーズのタイトル
- 種類がレベルの属性コード
- 種類がレベルの表示順
- 種類がレベルの属性名

実施手順

1. インプットは《3.3.1 条件に当てはまるキャッシュ情報のリストを取得する》で取得したシリーズのキャッシュ情報と、《3.1 ユーザー属性情報テーブルから、検索条件となる属性情報を取得する》で取得した属性情報
2. シリーズごとにループをまわす
3. 《3.1 ユーザー属性情報テーブルから、検索条件となる属性情報を取得する》で取得した属性情報ごとにforループをまわす
4. 《3.1 ユーザー属性情報テーブルから、検索条件となる属性情報を取得する》で取得した属性情報ごとに、シリーズに紐づく属性と一致するかをチェックする。
5. 属性が一つも紐づいていない場合、レベルの表示順を基準にMapに保存する（データの保存先を参照）
6. 一致するものであればレベルの表示順を基準にMapに保存する（データの保存先を参照）
7. 一致しない属性があった場合、その時点でbreakし次のシリーズ要素のチェック処理に入る
8. 全ループ終了後Mapが空の場合、処理を終了する

``` text
【具体例】
ユーザーに紐づく属性の検索条件が下記の場合
区分 = 国立
文理 = 文系
コース = 最難関

部分集合の導出条件は下記となる

(属性種類 = 区分 AND 属性 = (国立 OR null)) 
AND (属性種類 = 文理 AND 属性 = (文系 OR null)) 
AND (属性種類 = コース AND 属性 = (最難関 OR null))
```

データの保存先

```java
Map<AttributeInfoDto, List<SeriesInfoDto>>

// キーは順に、レベルの属性コードである

public class AttributeInfoDto {
    private String code;
    private String name;
    private int displayOrder;
}

public class SeriesInfoDto {
    private long seriesWrappingContentsId;
    private String title;
    private String seriesId;
    private String mode;
    private String learningSetImgName;
}
```

### 3.4 レベルごとにシリーズ内のコンテンツ情報を取得する

《3.3.3 属性種類コード、属性コードが検索対象、もしくはnullであるモノに絞り込む》で取得したデータをもとに、下記の手順でシリーズ内のコンテンツ情報を取得する

1. レベルごとにループをまわす
2. レベルの属性コード、属性名を変数にセットする
3. シリーズIDをキーとして、BLOBからシリーズ内のコンテンツ情報（シリーズ）を取得する（取得は[共通ロジック](/docs/docs/02_バックエンド/02_設計/処理説明書/00_共通/【処理説明書】BLOB内のJSONを取得する共通ロジック.md)を参照）
4. [外部サービスコンテンツの表示可否を判定する共通処理](../00_共通/【処理説明書】外部サービスコンテンツの表示可否を判定する共通処理.md)を呼び出し、３で取得したシリーズ情報を表示可能なもののみに絞り込む。
5. JSONをもとに、キー問題情報から必要な項目をjavaオブジェクトに変換する。変換時に以下の処理を行う。  
  ・ マスタデータではpriority降順をキー問題を表示したい順にデータ投入しているため、priority降順に並べ直す。  
  ・[外部サービスコンテンツの表示可否を判定する共通処理](../00_共通/【処理説明書】外部サービスコンテンツの表示可否を判定する共通処理.md)を呼び出し、キー問題情報を表示可能なもののみに絞り込む。
6. ４で取得したシリーズ情報のリストでループをまわし、7~12の処理を実行する
7. シリーズのタイトルを変数にセットする
8. ユーザーIDをもとに演習状態のリストを取得する
9. シリーズIDをキーとして、シリーズ内のコンテンツ情報（キー問題情報）をBLOBから取得する（取得は[共通ロジック](/docs/docs/02_バックエンド/02_設計/処理説明書/00_共通/【処理説明書】BLOB内のJSONを取得する共通ロジック.md)を参照）
10. JSONをもとに、キー問題情報から必要な項目をjavaオブジェクトに変換する。変換する際に、マスタデータではpriority降順をキー問題を表示したい順にデータ投入しているため、変換時にpriority降順に並べなおす
11. キー問題のラッピングコンテンツIDに対応する演習状態を、6で作成したJavaオブジェクトにセットする
12. ７で作成したJavaオブジェクトを変数にセットする

``` java
public class LevelSetDto extends LevelDto{
    private List<KeyQuestionSetDto> keyQuestionSets;
}

public class LevelDto {
    private String levelCode;
    private String levelName;
}

public class KeyQuestionSetDto extends SeriesInfoDto {
    private List<KeyQuestionWithinLearningSetsDto> keyQuestions
    private Integer answerId;
}

public class SeriesInfoDto {
    private long seriesWrappingContentsId;
    private String title;
    private String seriesId;
    private String mode;
    private String learningSetImgName;
}


public class KeyQuestionWithinLearningSetsDto {
    private long wrappingContentsId;
    private String keyQuestionId;
    private String title;
    private String exerciseId;
    private String selfTalkId;
    private boolean hasRecommendContents;
    private String thumbnailFileName;
    private String thumbnailFileVersion;
    private ExerciseStatusEnum status;
    private String mode;
    private List<Integer> filterIds;
}
```

## 4. エラー処理

| No | ステータスコード | メッセージ          |
|----|----------|----------------|
| 1  | 400      | 対象が存在しません。 |
