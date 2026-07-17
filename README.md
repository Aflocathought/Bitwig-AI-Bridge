# Bitwig AI Bridge

这个项目把 Bitwig Studio Extension API 接到本机 MCP：

```text
Codex --stdio/MCP--> Kotlin MCP server --TCP 32123--> Bitwig .bwextension
```

当前版本：

- Bitwig 扩展：`0.5.0`
- MCP 服务器：`0.4.0`
- Bitwig Extension API：`25`
- MCP Java SDK：`2.0.0`

## 构建

在项目根目录运行：

```powershell
.\gradlew.bat test jar :mcp-server:test :mcp-server:jar
```

产物：

- `build/libs/BitwigAiBridge.bwextension`
- `mcp-server/build/libs/bitwig-ai-bridge-mcp-0.4.0.jar`

## 安装 Bitwig 扩展

把 `BitwigAiBridge.bwextension` 复制到：

```text
%USERPROFILE%\Documents\Bitwig Studio\Extensions\
```

在 Bitwig 中添加或重载 `AI Bridge`。由于当前 Bitwig 的 `RemoteSocket.getPort()` 可能持续返回 `-1`，扩展等待约 5 秒后会确认请求端口 `32123`。

## 注册 Codex MCP

```powershell
codex mcp add bitwig -- java -jar D:\Programming\bitwig-ai-bridge\mcp-server\build\libs\bitwig-ai-bridge-mcp-0.4.0.jar
```

修改 MCP 配置后需要重启 Codex 或开始一个新任务。可用环境变量：

- `BITWIG_AI_BRIDGE_HOST`，默认 `::1`
- `BITWIG_AI_BRIDGE_PORT`，默认 `32123`

## MCP 工具

读取工具：

- `bitwig_ping`：检查 Bitwig 与扩展是否在线
- `bitwig_capabilities`：读取扩展能力与安全限制
- `bitwig_get_transport`：读取播放、录音、BPM 和播放位置
- `bitwig_get_project_tracks`：读取轨道类型、是否支持 MIDI、设备链与真正的 instrument device，以及每条轨道的 Launcher pattern
- `bitwig_get_selected_clips`：检查当前是否选中了 launcher 或 arranger clip

Transport 写入工具（非破坏性、幂等）：

- `bitwig_transport_play`：开始播放
- `bitwig_transport_stop`：停止播放
- `bitwig_transport_set_tempo`：设置 20–666 BPM
- `bitwig_transport_set_position`：跳转到非负 beat 位置

Clip/Note 写入工具：

- `bitwig_prepare_launcher_clip`：按 `trackIndex + sceneIndex` 自动选择已有 Launcher clip，或在精确空槽创建 clip
- `bitwig_write_note_clip`：一次调用向当前选中的 launcher 或 arranger clip 批量写入音符

典型的无手动选择流程：

1. 调用 `bitwig_get_project_tracks` 找轨道与 pattern 坐标。
2. 调用 `bitwig_prepare_launcher_clip` 定位目标；空槽需要显式传 `createIfMissing=true`。
3. 轮询 `bitwig_get_selected_clips`，直到 `launcherExists=true` 且坐标匹配。
4. 调用 `bitwig_write_note_clip` 批量写入。

每个音符使用紧凑元组：

```text
[startBeat, midiPitch, durationBeats, velocity?, channel?]
```

省略力度和通道时使用请求级的 `defaultVelocity`（默认 100）与 `defaultChannel`（默认 0）。例如：

```json
{
  "target": "launcher",
  "stepSizeBeats": 0.25,
  "replaceExisting": true,
  "defaultVelocity": 96,
  "notes": [
    [0, 60, 1],
    [0, 64, 1],
    [0, 67, 1],
    [1, 62, 1, 110]
  ]
}
```

`startBeat` 必须对齐 `stepSizeBeats`。当前网格为 512 步，单次最多 2048 个音符；`stepSizeBeats=0.25` 时可覆盖 128 拍（32 个 4/4 小节）。`replaceExisting=true` 会先清空网格中的音符，因此该 MCP 工具标记为可能破坏性。

轨道清单当前观察前 64 条轨道、每条轨道前 128 个 Launcher scene；响应会返回总数与是否截断。Bitwig API 25 没有遍历编曲时间线全部 clip 的接口，所以 `launcherPatternCount` 只统计 Clip Launcher 中有内容的槽，不能代表 Arranger 中分离片段的数量。

“Piano”等语义通过轨道名、轨道类型、完整设备链、`instrumentDevices` 与设备预设名共同判断。第三方插件不一定向 Bitwig 暴露足够具体的音色名称。

`bitwig_prepare_launcher_clip` 会由插件自动改变 Bitwig 的 Launcher 选择；它消除了人工选择步骤，但并非完全不改变界面选择。

## Bitwig TCP 协议

Bitwig `RemoteConnection` 的入站消息要求：

1. 4 字节无符号大端消息长度
2. UTF-8 JSON 消息体

Bitwig 扩展返回 UTF-8、换行分隔的 JSON。MCP 服务器会维护并复用一条 TCP 连接；连接失效时自动重连一次。

## 安全边界

当前桥接开放轨道/Launcher pattern 读取、受约束的 Transport 控制、Launcher clip 定位/显式创建，以及批量 note 写入。音符工具对目标、网格、数量、音高、力度、通道和时值做双层 Schema/协议验证；尚未开放录音、删除轨道或任意文件访问。

