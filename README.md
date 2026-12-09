# CalcDemo

一个零依赖的最小安卓计算器，用来验证「GitHub Actions 云端编译出 APK」这条链路。

## 怎么用

1. 打开仓库的 **Actions** 页面
2. 选左侧 `Build APK`，点 `Run workflow`（推代码时也会自动跑）
3. 等 3～6 分钟，进那次运行记录
4. 页面最下方 **Artifacts** 里下载 `calculator-apk.zip`，解压得到 `app-debug.apk`
5. 传到手机安装（需允许「安装未知来源应用」）

## 结构

```
app/src/main/java/com/andy/calc/MainActivity.kt   # 全部逻辑和界面，不依赖第三方库
app/build.gradle.kts                              # AGP 8.5.2 / Kotlin 1.9.24 / compileSdk 34
.github/workflows/build.yml                       # 构建流水线
```

## 说明

- 产物是 **debug 签名**，可以直接安装使用，但不能上架应用商店
- 要出正式包，把 keystore 编码后放进仓库 Secrets，在 workflow 里 `apksigner` 签名
- 支持 `+ − × ÷`、百分比、正负号、退格、清除
