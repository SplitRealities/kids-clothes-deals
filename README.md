# Kids Clothes Deal Tracker

The deal list for the Kids Clothes Deals Android app and its web page. Each time the app opens it downloads
`deals.json` from this repo (`https://raw.githubusercontent.com/SplitRealities/kids-clothes-deals/main/deals.json`).
If it can't, it shows the last list it saved on the phone.

- **Android APK:** the latest build is always on the [`latest` release](../../releases/tag/latest) (built by `.github/workflows/build-apk.yml`).
- **Web page:** `index.html` (same app, with the list built in). Rebuild it after editing deals with `python3 scripts/build_page.py`.

## deals.json format

```json
{
  "updated": "Dec 1, 2026",
  "deals": [
    {
      "store": "target",
      "category": "Outerwear",
      "brand": "Cat & Jack",
      "name": "Kids' Hooded Puffer Jacket - Cat & Jack",
      "price": 18.00,
      "was": 30.00,
      "pct": 0,
      "ages": ["kids", "big"],
      "gender": "unisex",
      "note": "Sale ends today",
      "source": "Target.com",
      "url": "https://www.target.com/p/-/A-94468709",
      "image": "https://content.gapinc.com/b/0062/659/048/cn62659048.png?width=737",
      "rating": 4.6,
      "ratingCount": 52,
      "reviews": ["Well insulated", "Most say sizing matches the chart"]
    }
  ],
  "sales": [ { "store": "gap", "title": "Gap Kids Cyber sale", "detail": "50% off everything" } ]
}
```

- `store`: `target`, `walmart`, `amazon`, `oldnavy`, `gap`, `carters` (Carter's and OshKosh), `childrensplace`, `kohls`, `hm`,
  or one of the extra stores `hanna`, `primary`, `abercrombie`, `burtsbees`, `rei`, `adidas`, `janieandjack`, `boden`,
  `nordstrom`, `macys`, `zappos`, `nike`, `footlocker`, `famousfootwear`, `dsw`, `skechers`, `crocs`,
  `striderite`, `newbalance`, `other`.
- `category`: one of `Tops`, `Bottoms`, `Dresses`, `Outerwear`, `Pajamas`, `Sets`, `Shoes`, `Accessories`.
- `ages`: any of `baby` (0–24m), `toddler` (2T–5T), `kids` (4–7), `big` (8–16). Kids' XS–XXL (4/5–14/16) is `["kids","big"]`.
- `gender`: `girls`, `boys` or `unisex` (the Girls and Boys filters also show unisex items).
- `was`: the regular price. Use `0` if unknown and put the advertised percent off in `pct`.
- `note`: these words turn on filters:
  - "ends today", "ends tonight", "today only", "last day", "hours left", "through Dec N" → **Ending soon**
  - "lowest", "all-time low", "record low" → **Lowest price ever** (also makes it an **Extreme** deal)
  - "code " → **Needs promo code**
- **Ratings are the store's own customer ratings** (not editor picks). `rating` (0–5) and `ratingCount` come from the product
  page; `reviews` is up to 5 short themes from customer reviews, **paraphrased**, never copied.
  Leave them out if the store page shows none. `url` must start with `https://`.
- `image` (optional): the product photo URL from the store's own product page (its og:image or main product image),
  starting with `https://`. Copy it exactly; never guess or build one. The app shows it as a thumbnail that enlarges on tap,
  and shows a plain clothing icon when there's no image or it fails to load. Pick a fairly large version (about 700–1000px)
  so the enlarged view is sharp. The Claude-hosted web page can't load outside images, so it always shows the icon.
  The Android app downloads photos itself with a normal phone-browser identity and caches them, so image servers that
  refuse in-app requests (Hanna Andersson, Carter's) still work. Always include the product `url` too, and only attach an
  image when you're sure it's the same product (exact name match). Known-good image hosts: content.gapinc.com (Gap, Old Navy),
  dw.cartersstorefront.com, hannaandersson.com/dw/image, i5.walmartimages.com, target.scene7.com.

## Daily refresh rules

1. Drop deals whose sale has ended (dated notes in the past, Cyber/"ends today" items from earlier days, or prices that changed).
2. Re-check kept deals where possible; update price, rating and notes.
3. Add new current deals from every store above, aiming for 50–90 total, with a few per main store where available.
4. **Shoes:** keep at least 30 current shoe deals (sneakers, snow and winter boots, rain boots, dress shoes, slippers,
   slides, cleats) across baby, toddler, little kid and big kid sizes. Good sources: Nike.com kids sale, adidas.com/us
   kids-shoes-sale, Kohl's sale kids shoes, Foot Locker / Kids Foot Locker kids sale, Zappos kids sale, REI kids winter
   boots deals, Famous Footwear, DSW, Skechers, Crocs, Stride Rite, New Balance, Target and Walmart. Name the age range in
   the item name (e.g. "Little Kids'", "Toddler", "Boys' Grade School") and map it to `ages`: Baby/Toddler → baby,
   toddler; Preschool / Little Kid → kids; Grade School / Big Kid / Junior → big.
5. Only put "lowest" in a note when a price tracker or deal editor says it's the lowest price ever / all-time low.
6. Set `updated`, run `python3 scripts/build_page.py` (it stamps `rev`, which tells the app this list is newer), check `deals.json` parses, commit and push to `main`.

## APK signing

Builds are signed with the Android debug key unless the repo has `KEYSTORE_B64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and
`KEY_PASSWORD` secrets, in which case a signed release build is made. With the debug key, installing a newer build may
require uninstalling the old one first (the watchlist is kept on the phone and would be cleared). Deal updates never
need a new APK.
