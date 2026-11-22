# 暂存（不参与编译）的源码

这里的代码**语法保留、逻辑未改**，只是当前无法编译，所以不放进 `src/main/java`。
需要时搬回 `src/main/java` 对应包下即可恢复编译。

## 为什么放在这里

| 内容 | 停用原因 |
|---|---|
| `compat/chipped`、`compat/emi`、`compat/litematica`、`compat/mkb`、`compat/quark`、`compat/sodium`、`compat/tomsstorage` | 这些模组在 26.3 没有对应 Fabric 版（或 API 已整代更换），编译期坐标不存在 |

## 怎么接回来

1. 确认依赖能作为编译期坐标解析（`build.gradle` 的 `modCompileOnly`）。
2. 把目录搬回 `src/main/java/net/p3pp3rf1y/sophisticatedstorage/compat/` 下同名包。
3. 在 `init/ModCompat.register()` 里补一行注册，并按需补入口点。
4. 客户端部分还需要在 `fabric.mod.json` 的 `client` 入口点里接回对应初始化调用。
