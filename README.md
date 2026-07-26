# Bitwig AI Bridge

这个项目把 Bitwig Studio Extension API 接到本机 MCP：

```text
Codex --stdio/MCP--> Kotlin MCP server --TCP 32123--> Bitwig .bwextension
```

当前版本：

- Bitwig 扩展：`0.54.0`
- MCP 服务器：`0.67.0`
- Bitwig Extension API：`25`
- MCP Java SDK：`2.0.0`

## 构建

在项目根目录运行：

```powershell
.\gradlew.bat test jar :mcp-server:test :mcp-server:jar
```

产物：

- `build/libs/BitwigAiBridge.bwextension`
- `mcp-server/build/libs/bitwig-ai-bridge-mcp-0.67.0.jar`

## 安装 Bitwig 扩展

把 `BitwigAiBridge.bwextension` 复制到：

```text
%USERPROFILE%\Documents\Bitwig Studio\Extensions\
```

在 Bitwig 中添加或重载 `AI Bridge`。由于当前 Bitwig 的 `RemoteSocket.getPort()` 可能持续返回 `-1`，扩展等待约 5 秒后会确认请求端口 `32123`。

## 注册 Codex MCP

```powershell
codex mcp add bitwig -- java -jar D:\Programming\bitwig-ai-bridge\mcp-server\build\libs\bitwig-ai-bridge-mcp-0.67.0.jar
```

修改 MCP 配置后需要重启 Codex 或开始一个新任务。可用环境变量：

- `BITWIG_AI_BRIDGE_HOST`，默认 `::1`
- `BITWIG_AI_BRIDGE_PORT`，默认 `32123`
- `BITWIG_AI_BRIDGE_PLUGIN_CATALOG_PATH`，可选；插件 ID catalog 的固定 JSON 路径。默认 `%USERPROFILE%\.codex\bitwig-ai-bridge\plugin-catalog.json`
- `BITWIG_AI_BRIDGE_PARAMETER_SEMANTICS_PATH`，可选；用户确认的参数语义 catalog 固定 JSON 路径。默认 `%USERPROFILE%\.codex\bitwig-ai-bridge\parameter-semantics.json`
- `BITWIG_AI_BRIDGE_WORKFLOW_RUNS_PATH`，可选；Song Workflow 单步执行账本的固定 JSON 路径。默认 `%USERPROFILE%\.codex\bitwig-ai-bridge\workflow-runs.json`，工具参数不能改写该路径
- `BITWIG_AI_BRIDGE_LAUNCHER_PERFORMANCE_RUNS_PATH`，可选；Launcher performance cue 防重放账本的固定 JSON 路径。默认 `%USERPROFILE%\.codex\bitwig-ai-bridge\launcher-performance-runs.json`

## MCP 工具

读取工具：

- `bitwig_ping`：检查 Bitwig 与扩展是否在线
- `bitwig_capabilities`：读取扩展能力与安全限制
- `bitwig_get_transport`：读取播放、录音、BPM、beat/秒播放位置与播放起点、精确 Punch In/Out beat 边界、Automation Write mode/targets 与 override 状态
- `bitwig_get_groove`：读取工程全局 Groove 开关，以及 Shuffle/Accent amount、rate、phase 的 normalized/raw/display
- `bitwig_get_master_recording`：读取官方 Project Master Recording observer 是否 ready、当前是否 active 和毫秒时长
- `bitwig_get_project`：读取工程名、修改状态、undo/redo、官方 Master Recording、独立 Master Bus、Cue Bus、全局 Solo/Mute/Arm 状态、可分页的有界轨道/Scene 层级、Scene 的 `selectedInEditor`、Mixer、每轨瞬态 `playingNotes`、当前有界轨道试听会话 `trackNoteAuditionSession`、轨道/Master/Scene/Launcher Slot RGB 颜色、录音/输入类型状态、设备链、Launcher pattern 与有界 Cue Marker 清单
- `bitwig_get_project_tracks`：`bitwig_get_project` 的向后兼容别名，旧调用方可以继续使用
- `bitwig_get_master`：通过官方 `createMasterTrack(0)` 单独读取 Master 的稳定 `channelId`、Mixer、RGB 颜色、VU、前 16 个设备、独立参数/预设焦点、layer/drum-pad nested banks，以及当前受守卫 PopupBrowser 会话
- `bitwig_get_vu_history`：读取 Master 与当前 all-channel TrackBank 的 100 ms 固定间隔、120 帧有界 stereo Peak/RMS 历史；支持 `afterSequence` 增量轮询、`trackChannelIds` 过滤、最大 120 帧返回，并报告 observer readiness、缓存丢帧、请求截断、最新采样年龄和按 Channel 聚合的最大 Peak/平均 RMS/活动帧摘要
- `bitwig_get_send_target_changes`：读取 Send 目标名称与官方 `sendChannelColor()` 的 1024 项有界变化 feed；支持 `afterRevision`、轨道 channelId 过滤和最大 256 项返回，并报告历史缺口。名称+颜色只是目标指纹，API 25 不提供目标 `channelId` 或稳定 ID
- `bitwig_get_project_changes`：轮询由官方 API 25 observers 汇总的 1024 项桥级工程变化 feed；每 500 ms 合并一次，支持 `afterRevision`、14 个领域过滤（含 `playing_notes`）和最大 256 项返回，并为每条事件给出应刷新 `bitwig_get_project`、Transport、Groove、Master Recording 或 selected clips 的工具。该 revision 不是 Bitwig 原生 Project ID/修订号，也不冒充对象 patch
- `bitwig_plan_song_workflow`：用声明式 Blueprint 对 fresh 工程、Transport、Groove 和 selected Clip 快照做 dry-run；返回 `observation → configuration → structure → devices → sound_design → clips → mixer` 分阶段差异、带身份守卫的既有 MCP 调用参数、异步刷新 barrier 和当前可安全执行的 `nextActions`，但绝不执行这些动作
- `bitwig_verify_song_workflow`：使用同一 Blueprint 只验证当前工程是否满足目标；返回结构化 issues、各阶段状态和官方 API 限制，不返回可执行 `nextActions`，也不修改工程
- `bitwig_get_song_workflow_runs`：按 `runId`、`executionKey` 或最近 1–100 项读取最多保留 256 项的持久执行账本；`started` 或 `failed_or_uncertain` 动作表示桥调用结果不确定，必须先重读权威快照，不能盲目重试
- `bitwig_plan_launcher_performance_cue`：对一个 1–64 动作的有序表演 cue 做只读预检，验证工程名、Track channelId、Scene/Clip 名称与当前有界窗口，返回目标身份摘要、精确 MCP actions 和 64 位 `planDigest`
- `bitwig_get_launcher_performance_runs`：从独立持久账本按 `runId`、`executionKey` 或最近记录读取 cue 执行状态；与 Song Workflow 账本分离
- `bitwig_get_selected_clips`：检查当前是否选中了 launcher 或 arranger clip，并通过官方 `Clip.getTrack()` 为两个 Cursor Clip 返回 owner Track 的 exists/channelId/name/position/type，再读取 Clip 的 loop/play/launch/RGB 属性；选中的 Launcher clip 还返回最多 4096 个现有 NoteOn 及逐音符表达，并显式报告 512 步观察窗口的边界、滚动状态、完整性风险与当前播放步
- `bitwig_get_actions`：以 128 项分页读取完整官方 `Application.getActions()` catalog，包括 ID、名称、分类 ID/名称和当前 menu text
- `bitwig_get_plugin_catalog`：搜索服务器侧持久化、由用户确认的 Bitwig/VST2/VST3/CLAP ID alias；同时明确返回不支持自动枚举已安装插件
- `bitwig_get_parameter_semantics`：搜索用户确认的 direct-parameter 语义 alias，可按插件 alias、value kind 或全文筛选；不会自动猜测参数用途

Song Workflow Blueprint 以精确 `projectName` 为总守卫，并可声明 Transport、Automation Write 录音准备、Recording Quantization、Project Cue、全局 Track 状态清理、Groove、有序 Scene、最多 64 条轨道、直接父组关系、Track/Scene/Master RGB、Mixer、轨道 performance routing、8 个 Send、每链 16 个顶层设备、Launcher Clip/音符和 Master。根级 `globalTrackStates` 可分别声明 `hasSoloedTracks:false`、`hasMutedTracks:false`、`hasArmedTracks:false`；若官方全工程 observer 为 true，则调用跨窗口的 `unsoloAll`/`unmuteAll`/`unarmAll`。只允许目标 false，因为无对象地址的全局原语不能可靠创建特定状态；该选项会明确影响 Blueprint 之外保留的额外轨道。根级 `cue` 可分别收敛官方 Cue output `volumeNormalized` 与 Cue/Master studio `mixNormalized`，两者均严格为 `0..1`，只生成快照差异。每轨 `performanceRouting` 可收敛 Crossfader `A/B/AB`；`effectTrackPreFader` 只接受 Effect Track。该对象强制要求 fresh `expectedChannelId`，不会用名称或当前 UI 选择猜测目标。输入端点与 monitor mode 仍只读，因为 API 25 不公开完整端点选择，monitor mode 合法枚举也未文档化。`automationWrite` 可收敛 `mode`、`arrangerEnabled`、`launcherEnabled`；启用任一写目标会自动带底层确认并把计划动作标为 destructive，因为后续播放/操作可能写入工程内容。`recordingQuantization` 可收敛官方 `OFF`/`1/32`/`1/16`/`1/8`/`1/4` 网格与音长量化开关。RGB 使用扁平的 `colorRed`、`colorGreen`、`colorBlue`，三项必须同时提供且各在 `0..1`；Scene 重命名会先形成刷新 barrier，避免随后用旧名称守卫写颜色。每个顶层轨道/Master 设备还可声明 `enabled`、目标 `presetName`、一页精确 Remote Controls，以及只通过用户确认 `parameterSemanticAlias` 寻址的 direct parameters；旧 Blueprint 的 `expectedPresetName` 保持兼容，空字符串表示不管理预设。默认要求位于 0 且完整无截断的 TrackBank；只要 Blueprint 使用 Scene/Clip，也要求位于 0 且完整的 SceneBank。设备插入只接受已确认的 `catalogAlias`。`parentKey` 必须指向 Blueprint 中的 Group，拓扑必须无环；移入现有非空 Group 要求 child 与 Group 都提供 fresh `expectedChannelId`，移回顶层则要求 source 提供该稳定守卫。Planner 不删除多余轨道、Scene、设备或 Clip；这些内容只产生 warning。轨道/Scene/设备创建、Group/顶层层级移动、设备独立 focus、legacy preset 加载、direct-parameter 窗口分页与 Launcher Clip 选择属于异步 barrier，调用方每次最多执行 `nextActions` 到首个 barrier，等待官方 observer 更新后重新规划，不能直接连续执行完整 `phases.actions`。

音色收敛始终使用最新设备 index/name/preset/type 和 track/Master channelId 组合守卫，不依赖 Bitwig 当前 UI 选择。一个设备 Blueprint 的 Remote Controls 必须位于同一精确页；其所有语义 direct parameters 必须落在同一个 512 项有界快照窗口。语义条目会再次校验关联插件 alias、设备名、全局 parameter index、官方 ID/name 与用户定义 normalized 范围。API 25 的非 UI 预设加载只剩 deprecated 的 512 项 legacy catalog；目标不在该有界目录或同名不唯一时，Planner 会阻塞而不是猜测。

Blueprint 的 Clip 范围仅覆盖 Launcher。音符只有在目标 Launcher Clip 已由桥程序化选中、且 512 步/4096 项 observer 明确完整时才会比较和建议写入；compact tuple 为 `[startBeat, pitch, durationBeats, velocity?, channel?]`，必须落在 `lengthBeats` 内。Clip 可再声明稀疏 `noteExpressions`，用 `noteIndex` 管理 release velocity、velocity spread、pan、timbre、pressure、gain、transpose、chance、occurrence、recurrence、repeat 与 muted；未声明的表达字段不纳入收敛。Chance/Occurrence/Recurrence/Repeat 值会要求对应 observer enable 状态为 true，append 过滤已满足音符后会安全重映射 action 的 `noteIndex`。`replaceExisting=true` 的建议可能清空可访问音符，因此 Planner 虽然自身只读，返回的对应 action 会如实标记 `destructive=true`。API 25 没有专用 `createGroupTrack`，所以缺失或空 Group 仍会阻塞；目标 Group 已存在且含安全直接子轨锚点时，Planner 会生成 `bitwig_move_tracks_into_group` barrier。`parentKey=null` 且当前仍在组内时则生成 `bitwig_move_tracks_to_top_level` barrier，并优先使用前/后 desired 顶层 sibling 作为精确锚点。两类动作都带完整工程顺序、source/target 名称、ID 和 nullable 父组守卫，排在重命名等会使守卫过期的结构动作之前；每个目标上下文每轮只收敛一步，刷新后继续规划。

Planner 在读取 Transport、Groove 与 selected Clip 的前后各取一次工程快照；若 `projectObservationRevision`、`projectChangeRevision`、工程名、窗口位置或总数改变，会最多重试三次而不是拼接竞争状态。响应返回 canonical `blueprintDigest` 和绑定当前 revisions、Blueprint 及 `nextActions` 的 `planDigest`。Executor 会重新采集一致快照、重算摘要，并在首个写入前再次检查工程 revisions；摘要或 revision 不一致即拒绝。

执行器在桥调用前把动作写为 `started`，返回后改为 `completed`。连接中断或任何无法证明请求未生效的异常记为 `failed_or_uncertain`，同一 `executionKey` 永远只回放账本而不再次调用桥。此时必须读取工程和 run ledger，确认实际状态后用 fresh plan 与新的 key 继续。正常执行后也只返回 `awaiting_refresh`：等待 change feed/observer 更新，再重新 plan；它不会把多次官方调用伪装成原子事务、自动 rollback 或自动 Undo。

Launcher performance cue 是与声明式 Song Workflow 分离的瞬态表演层。Cue action 支持 `launch_scene`、`launch_clip`、`launch_last_track_clip`、Scene/Clip release、单轨/全局 stop、单轨/全局 return-to-arrangement、`transport_set_position` / `transport_play` / `transport_record` / `transport_stop`，以及 `master_recording_start` / `master_recording_stop`，共 15 类。可选的成对 `expectedTransportPlaying + expectedTransportRecording` 会进入计划摘要并在执行前复验；四类 Transport action 强制要求该精确守卫。MasterRecorder action 同样要求 `expectedMasterRecordingActive` 精确匹配，并保留 `confirmStart=true` / `confirmStop=true`；stop 还绑定最小时长，但不把持续增长的精确时长写入 planDigest。设置播放头还要求 `expectedTransportPositionBeats` 与停止状态下的当前官方 position observer 精确匹配，目标 `positionBeats` 限制为 `0..10,000,000`。Planner 的 `planDigest` 绑定 cue、严格顺序和所有实际目标身份，但除调用方显式守卫外，有意不绑定持续变化的播放位置、录音时长及全局 observer revision。执行器仍会在开始前重新采集身份稳定快照、重算摘要，并由每个底层调用再次验证工程、channelId、Scene/Clip 名称和录音状态。

`bitwig_execute_launcher_performance_cue` 要求完整 `cue`、调用方唯一 `executionKey`、fresh `expectedPlanDigest` 和 `confirmExecute=true`。含 `transport_record` 时还必须提供 `confirmDestructiveActions=true`；record 必须是 cue 第一项，或只允许一个领先的 `transport_set_position`，也可紧随一个位于开头或定位后的 `master_recording_start`。Master Recording start 每 cue 最多一次，只能是首项或紧随唯一 position，且不能与 stop/`transport_stop` 同 cue；stop 每 cue 最多一次、必须是末项，并可放在 Launcher/return/`transport_stop` 之后完成实时 Master 输出录音。位置动作本身也必须是第一项、每 cue 最多一次，并只接受 stopped/non-recording 状态。典型完整 capture 分阶段执行 `transport_set_position → master_recording_start → transport_record → launch_scene`，在段落边界提交新的 active cue，最后执行 Launcher/return/`transport_stop → master_recording_stop`。每个阶段使用独立 executionKey，调用方依据 `bitwig_get_transport.positionBeats` 和 `bitwig_get_master_recording.durationMilliseconds` 决定何时提交；服务器没有 beat scheduler，API 25 也不返回 Master Recording 输出路径或格式。每次桥调用前后都写入独立的 256 项持久账本，相同 key 永不重放；异常停止后续动作并记为 `failed_or_uncertain`。

工程与结构写入工具：

- `bitwig_project_undo` / `bitwig_project_redo`：按快照中的 `canUndo` / `canRedo` 执行；可能回退工程内容，标记为 destructive、非幂等
- `bitwig_execute_song_workflow_step`：只执行 fresh `bitwig_plan_song_workflow` 返回的精确 `nextActions` 前缀。必填完整 `blueprint`、调用方唯一 `executionKey`、64 位 `expectedPlanDigest` 与 `confirmExecute=true`；所选前缀含破坏性动作时再要求 `confirmDestructiveActions=true`。整体标记 destructive、non-idempotent，单个动作仍在账本中保留真实属性
- `bitwig_execute_launcher_performance_cue`：执行 fresh performance/capture plan 的全部有序动作；因可包含 Arranger recording，整体 annotations 保守标记 destructive、non-idempotent。实际每个 action 在独立 executionKey 账本中保留自身 destructive 属性
- `bitwig_set_track_page`：把 64 项 all-channel TrackBank 观察窗口移动到绝对 `startIndex`；只改变桥的观察状态，不修改工程内容
- `bitwig_set_scene_page`：把 128 项 Scene/Launcher-slot 观察窗口移动到绝对 `startIndex`；只改变桥的观察状态，不修改工程内容
- `bitwig_set_project_cue`：幂等设置官方 Project Cue output volume 和 Cue/Master studio mix，均为 normalized `0..1`
- `bitwig_clear_project_track_states`：对窗口内外全部轨道执行官方 `unsoloAll`、`unmuteAll`、`unarmAll`；至少一个 clear flag 为 true
- `bitwig_set_groove`：幂等写入工程全局 Groove 开关与 Shuffle/Accent normalized `0..1` 参数
- `bitwig_set_master_mixer`：用精确 Master `channelId` 守卫写入 volume、pan、mute、solo、activated；至少一个字段，normalized 数值严格为 `0..1`
- `bitwig_set_master_color`：用精确 Master `channelId` 守卫写入完整 `red + green + blue`，每个分量严格为 normalized `0..1`
- `bitwig_insert_master_device` / `bitwig_replace_master_device`：在 Master 链首/链尾按 Bitwig/VST2/VST3/CLAP ID 插入，或在完整设备组合身份和 `confirmReplace=true` 下替换
- `bitwig_upsert_plugin_catalog_entry`：用 `alias + provider + deviceId + displayName + confirmInstalled=true` 创建或幂等更新插件 ID alias；可选保存 vendor/category/notes
- `bitwig_remove_plugin_catalog_entry`：用 `alias + expectedProvider + expectedDeviceId + confirmRemove=true` 精确删除 catalog 元数据；不会删除或修改 Bitwig 中的设备
- `bitwig_upsert_parameter_semantic`：把 fresh focus 快照中的 `deviceName + parameterIndex + parameterId + parameterName` 绑定到插件 alias、语义 role、value kind、单位及可选 normalized 安全范围；要求 `confirmObserved=true`
- `bitwig_remove_parameter_semantic`：用 semantic alias、expected plugin alias、expected parameter ID 和 `confirmRemove=true` 删除语义元数据；存在语义引用时相应插件 alias 不能先删除
- `bitwig_set_master_device_enabled` / `bitwig_set_master_device_ui`：幂等设置 Master 设备 bypass 和窗口/展开区 UI 状态
- `bitwig_duplicate_master_device` / `bitwig_move_master_device` / `bitwig_delete_master_device`：用 Master channelId、设备 index/name/preset 守卫结构编辑；删除要求 `confirmDelete=true`
- `bitwig_focus_master_device_parameters`：用独立命名 CursorDevice 聚焦 Master 设备和 Remote Controls page，不依赖当前 UI 选择
- `bitwig_set_master_device_remote_control`：用设备、page 与参数名称组合守卫写入 normalized Remote Control
- `bitwig_manage_master_device_remote_control_automation`：对精确守卫的 Master Remote Control 执行官方 touch 写入手势、reset、恢复自动化控制，或显式确认后删除该参数的全部自动化
- `bitwig_set_master_device_direct_parameter` / `bitwig_set_master_device_direct_parameter_page`：按官方 parameter ID/name/global index 守卫写入，并分页读取 512 项 direct-parameter 窗口
- 通用预设、nested 与 PopupBrowser 工具新增 `target="master"`：使用 `expectedMasterChannelId` 替代普通轨的 `trackIndex + expectedChannelId`，其余设备、nested channel/device、catalog/result 守卫保持一致；省略 `target` 时继续使用旧的普通轨行为
- `bitwig_create_track`：创建 `audio`、`instrument` 或 `effect` 轨；`position=-1` 表示追加
- `bitwig_rename_track`：用 `trackIndex + expectedChannelId` 安全重命名轨道
- `bitwig_duplicate_track`：复制守卫轨道，刷新快照获取新副本的 `channelId`
- `bitwig_move_track`：用 source/destination 两个 `channelId` 守卫把轨道移动到目标前或后
- `bitwig_plan_track_batch_move`：只读预检 1–63 条轨道的顺序移动和直接父组变化；要求工程不超过 64 轨且 fresh `bitwig_get_project` 已完整覆盖工程，并精确提交工程名、总轨数、全部 `channelId` 顺序，以及每个 source/destination 的 index、ID、名称和 nullable 父组 ID
- `bitwig_move_tracks_batch`：在相同强守卫与 `confirmMove=true` 通过后，以一次官方 `InsertionPoint.moveTracks(Track...)` 调用按 source 列表顺序移动；非破坏性、幂等，成功后必须刷新工程验证
- `bitwig_plan_track_batch_copy`：用相同完整工程清单和层级身份做只读预检，验证 1–63 个顺序 source 与一个不同的 destination；拒绝同时复制 Group 及其后代、或把目标放在 source Group 后代中
- `bitwig_copy_tracks_batch`：在 `confirmCopy=true` 后提交一次官方 `InsertionPoint.copyTracks(Track...)`；复制会累积所以 non-idempotent，void API 不返回成功状态或新 `channelId`，必须刷新工程确认
- `bitwig_plan_track_grouping`：只读预检把观察顺序中的 1–63 条轨道移到一个现有非空 Group 的 `start` / `end`，或相对精确 `targetChild` 放在 `before` / `after`；目标 child 必须是该 Group 的非 source 直接子轨，若位置已经完全满足则返回 no-op
- `bitwig_move_tracks_into_group`：在相同完整工程清单、source/Group/可选 sibling 身份和 `confirmMove=true` 守卫下提交一次官方 `moveTracks`；空 Group 或无法推导非 source 直接子轨锚点时拒绝，不伪造 API 25 不具备的 first-child insertion
- `bitwig_plan_track_top_level_move`：只读预检把有序 sources 移回工程顶层的 `start` / `end`，或相对精确顶层 `targetTrack` 放在 `before` / `after`；要求相同的完整工程清单并识别已满足 no-op
- `bitwig_move_tracks_to_top_level`：在完整工程顺序、source/可选顶层 sibling 身份与 `confirmMove=true` 通过后，以一次官方 `moveTracks` 移出 Group 或重新定位顶层轨道；目标锚点若不再是顶层则拒绝
- `bitwig_delete_track`：同时要求 `channelId`、精确轨道名和 `confirmDelete=true`；标记为 destructive、非幂等
- `bitwig_create_scenes`：一次追加 1–64 个空 Scene
- `bitwig_create_scene_from_playing_clips`：用精确总 Scene 数守卫和 `confirmCreate=true`，从全部正在播放的 Launcher clips 捕获一个新 Scene
- `bitwig_select_scene_in_editor` / `bitwig_show_scene_in_editor`：用 `sceneIndex + expectedName` 精确选择 Scene 或使其在 Bitwig UI 中可见；仅改变 UI，选择状态可由 `selectedInEditor` 刷新验证，单纯可见性不可观察
- `bitwig_rename_scene`：用 `sceneIndex + expectedName` 快照守卫重命名 Scene
- `bitwig_set_scene_color`：用相同 Scene 名称守卫写入完整 normalized RGB 三元组，不依赖当前编辑器选择
- `bitwig_duplicate_scene`：复制名称守卫的 Scene
- `bitwig_move_scene`：用源/目标 Scene 名称双守卫调整段落顺序
- `bitwig_plan_scene_batch_copy`：对完整且未截断的 ≤128 Scene 清单做只读复制预检；要求工程名、总数、每个 Scene 的 index/name/clipCount/RGB 指纹、严格升序 sources、独立 destination 与 before/after
- `bitwig_copy_scenes_batch`：在相同强守卫和 `confirmCopy=true` 后，以一次官方 `InsertionPoint.copySlotsOrScenes(...)` 提交有序 Scene 批量复制；复制会累积，因此 non-idempotent，官方 void 调用不返回新 Scene 地址或成功状态
- `bitwig_plan_scene_batch_move`：用完整 Scene 指纹做只读移动预检，并识别 sources 已经紧邻 destination 的精确 no-op
- `bitwig_move_scenes_batch`：在 `confirmMove=true` 后以一次官方 `InsertionPoint.moveSlotsOrScenes(...)` 提交；非破坏性、幂等，但仍需刷新工程验证实际顺序
- `bitwig_delete_scene`：要求精确名称和 `confirmDelete=true`，会删除 Scene 内全部 clips
- `bitwig_create_cue_marker`：仅在 transport 停止且 `expectedPositionBeats` 与最新位置一致时，在当前播放头创建 Cue Marker
- `bitwig_rename_cue_marker` / `bitwig_move_cue_marker` / `bitwig_launch_cue_marker`：用 bank index、精确名称和 beat 位置三重守卫编辑或启动 Marker
- `bitwig_delete_cue_marker`：在同一三重守卫外要求 `confirmDelete=true`，标记为 destructive、非幂等
- `bitwig_insert_device`：用官方 Bitwig UUID、VST2 ID、VST3 class ID、CLAP ID，或已确认的 `catalogAlias`，在守卫轨道的设备链首/尾插入设备
- `bitwig_replace_device`：用同样的直接 ID 或 `catalogAlias` 通过官方 replacement insertion point 替换精确守卫的设备；必须传 `confirmReplace=true`，标记为 destructive、非幂等
- `bitwig_set_device_enabled`：用轨道、设备名和预设名守卫幂等启用或 bypass 设备
- `bitwig_set_device_ui`：幂等设置插件窗口、设备展开、Macro/Remote Controls/Parameter Page 区域可见性；改变 Bitwig UI，不操作插件 GUI 内部控件
- `bitwig_duplicate_device`：复制守卫设备，随后刷新设备链
- `bitwig_move_device`：在同轨或跨轨移动设备，源和目标都用 channel/device/preset 快照守卫
- `bitwig_copy_device_to_chain`：把普通轨或 Master 中精确守卫的顶层设备复制到任一普通轨或 Master 设备链的首/尾；两端 channelId 都必须匹配
- `bitwig_move_device_to_chain`：执行相同范围的跨链移动；会移除来源，额外要求 `confirmMove=true`，标记为 destructive、非幂等
- `bitwig_plan_device_batch_move`：只读预检同一来源链中 1–16 个顶层设备的批量移动；支持普通轨与 Master 任意组合，并可定位到目标链首/链尾或精确目标设备前/后。要求 fresh 工程名、两端 channelId、两端完整且未截断的设备数量/顺序，以及每个设备的 index/name/preset/type 全部匹配
- `bitwig_move_devices_batch`：在相同强守卫与 `confirmMove=true` 下，以一次官方 `InsertionPoint.moveDevices(Device...)` 提交 source 列表；非破坏性、幂等，但 API 25 不保证 vararg 顺序语义、原子事务或回滚，成功后必须刷新两端设备链验证
- `bitwig_delete_device`：要求完整设备地址与 `confirmDelete=true`，标记为 destructive、非幂等

轨道和 Scene 创建 API 不会同步返回新对象。成功响应会返回 `inventoryRefreshPending=true`；必须重新调用 `bitwig_get_project`，再用新的 `channelId` 或 Scene 名称快照继续操作。

设备插入同样是异步且 API 对未知/不兼容 ID 会静默忽略，因此成功只表示请求被接受；响应固定返回 `verificationRequired=true`，调用方必须刷新设备链确认。API 25 没有“已安装插件目录”枚举，PopupBrowser 结果也不提供 canonical 插件 ID，因此 catalog 只保存用户通过 `confirmInstalled=true` 明确确认的 ID。它不会扫描磁盘或 Bitwig 数据库，且工具调用不能改写存储路径。顶层轨道、Master 与 nested chain 的六个 insert/replace 工具均接受互斥的 `provider + deviceId` 或 `catalogAlias`；alias 解析后响应会回显实际 provider/deviceId，仍必须刷新设备链验证结果。

API 25 的 direct-parameter observer 只公开参数 ID、名称、normalized value 和格式化 display，并没有用途、类别或单位元数据。参数语义 catalog 因此只接受 `confirmObserved=true` 的人工确认条目，不做名称启发式推断。`bitwig_get_project`、兼容别名和 `bitwig_get_master` 会在 cursor device name、全局 index、官方 ID 与名称全部一致时把匹配语义附到参数快照；不匹配时保持原始官方快照。语义 alias 的 `minimumNormalized` / `maximumNormalized` 是用户定义的写入安全边界，不冒充插件的物理量程。

设备参数采用两阶段、独立于 Bitwig UI 选择的命名 cursor：

1. `bitwig_focus_device_parameters` 用 `channelId + deviceIndex + deviceName + presetName` 对准设备与 Remote Controls 页。
2. 刷新 `bitwig_get_project`，直到轨道的 `deviceParameterFocus.ready=true`；每个 Remote Control 同时返回基础 normalized/raw/display、`hasAutomation` 和自动化调制后的 normalized/raw/display。桥保存官方返回的全部 direct parameter ID、名称和 normalized 值，快照通过 `directParameterStartIndex` 返回 512 项窗口。为遵守 API 性能建议，每个窗口只为前 64 项观察格式化 display；总数、窗口容量和截断状态单独返回。
3. `bitwig_set_device_remote_control` 用 channel、device/preset、Remote Controls page、parameter 四层精确守卫写入 `valueNormalized`。
4. `bitwig_set_device_direct_parameter_page` 把 512 项窗口移动到任意合法全局参数索引；`bitwig_set_device_direct_parameter` 可继续使用全局 parameter index + 官方 ID + 名称，也可改传互斥的 `parameterSemanticAlias`。语义 alias 会还原同一组官方守卫，并额外校验精确 device name、插件 catalog 引用及用户配置的 normalized 范围；桥内仍以 16384 级分辨率量化。
5. `bitwig_set_device_preset_filter` 可按目录中精确 category/creator index + name 设置筛选；`bitwig_load_device_preset` 再按精确 target preset index + name 加载；两者都支持 `target=master`。
6. 焦点设备如果暴露 layer 或 drum pad，`deviceParameterFocus.layers` / `drumPads` 返回 16-channel 分页窗口、内部 Mixer 和每个 channel 的 8-device 分页窗口。
7. `bitwig_set_device_nested_bank_page` 翻动 layer/drum-pad channel 窗口；`bitwig_set_device_nested_device_page` 再翻动精确 nested channel 的内部设备链。
8. `bitwig_set_device_nested_channel_mixer` 用父设备身份以及 nested channel 的 `channelId + name` 双层守卫写入 volume、pan、mute、solo 和 activate。
9. `bitwig_insert_nested_device`、`bitwig_replace_nested_device`、`bitwig_set_nested_device_enabled`、`bitwig_duplicate_nested_device`、`bitwig_move_nested_device` 与 `bitwig_delete_nested_device` 在当前精确 layer/drum-pad chain 内完成结构写入；普通轨和 Master 都支持。除父设备和 nested channel 守卫外，还要求 nested device 的 index + name + preset。替换/删除必须显式确认。
10. `bitwig_focus_nested_device_parameters` 把第二个独立命名 CursorDevice 对准某个精确 nested device；普通轨和 Master 共用同一工具，`target=master` 时使用 `expectedMasterChannelId`。刷新到 `nestedDeviceParameterFocus.ready=true` 后，可用 `bitwig_set_nested_device_remote_control`、`bitwig_set_nested_device_direct_parameter` 与 `bitwig_set_nested_device_direct_parameter_page` 控制内部乐器/效果器，也可用 `bitwig_set_nested_device_preset_filter` / `bitwig_load_nested_device_preset` 读取筛选并加载精确 legacy preset。direct parameter 写入同样接受 `parameterSemanticAlias`；写入会重新校验父设备、nested channel ID/name、nested device index/name/preset、page、parameter 或 catalog 项身份；normalized 值严格为 `0..1` 且受语义范围进一步约束。
11. `bitwig_copy_nested_device_to_chain` / `bitwig_move_nested_device_to_chain` 使用官方 `InsertionPoint.copyDevices/moveDevices`，把精确守卫的 nested device 复制或移动到同一已聚焦父设备下另一个 layer/drum-pad chain 的首/尾。来源与目标 channel 都必须存在于当前有界快照；move 会移除来源，要求 `confirmMove=true` 并标记 destructive、non-idempotent。
12. 顶层与 nested 的参数焦点还返回官方 `ChainSelector`：`chainCount`、`activeChainIndex`，以及 active chain 的 `channelId/name`。`bitwig_set_device_active_chain` / `bitwig_set_nested_device_active_chain` 支持普通轨和 Master；写入必须同时匹配设备完整身份、独立 cursor 焦点、`expectedChainCount` 与 `expectedActiveChainIndex`，因此容器链在请求前变化会被拒绝。
13. 顶层与 nested 参数焦点返回 `sampleName`、`hasSlots`、`slotNames`，用于识别采样器素材和设备 slot。`bitwig_set_nested_device_ui` 把插件窗口及展开区 UI 控制扩展到普通轨/Master 的 layer/drum-pad 内部设备；至少一个字段，且只改变 Bitwig UI，不控制插件 GUI 内部参数。

`bitwig_manage_device_remote_control_automation`、`bitwig_manage_master_device_remote_control_automation` 和 `bitwig_manage_nested_device_remote_control_automation` 使用同一套强守卫：精确 channel/device/page/parameter 地址加 `expectedHasAutomation`。`write_gesture` 要求 `valueNormalized + confirmAutomationWrite=true`，并以官方 `touch(true) → set → touch(false)` 使用 Bitwig 当前播放位置和 Automation Write 状态；`delete_all_automation` 要求 `expectedHasAutomation=true + confirmDeleteAutomation=true`。另支持 `reset_value` 和 `restore_automation_control`。三个工具均标记 destructive、non-idempotent；API 25 不公开结构化自动化点，桥不会声称能枚举、创建、精确定位或移动自动化点。

普通轨与 Master 的顶层和 nested 参数 cursor 都由官方 `createCursorDevice(name, 0)` 创建，并通过公开的 `CursorDevice.selectDevice(Device)` 聚焦，不跟随也不改变 Bitwig 当前 UI 设备选择。设备、nested channel 或页发生移动时，旧快照写入会返回 `invalid_state`。设备 section 可见性 API 仍是公开 API 25，但 Macro/Parameter Page section 已被 Bitwig 标记 deprecated；桥仅为与现有顶层工具一致而包装并如实保留该限制。

预设名称、category 和 creator 列表来自官方 `Device` API，但 Bitwig 已将这组列表/索引方法标记为 deprecated，建议未来迁移到 Browser session。桥会如实报告 `legacyDevicePresetCatalogDeprecatedByBitwig=true`；当前工具仍完全使用公开 API 25，不涉及反射或未文档化包。

现代 PopupBrowser 工作流使用官方推荐的 `ControllerHost.createPopupBrowser()`，并明确改变 Bitwig UI：

1. `bitwig_open_popup_browser` 用 `insert_start`、`insert_end` 或 `replace` 打开受轨道/设备身份守卫的设备浏览器上下文；`target=master` 时改用独立 Master channel/device 守卫。`operation=insert_clip` 则调用官方 `ClipLauncherSlot.browseToInsertClip()`，只接受普通轨、精确 Scene 名称和 `expectedHasContent=false` 的空 Launcher 槽，可浏览并导入 Bitwig 提供的 MIDI/Audio Clip 内容。
2. 普通轨刷新 `bitwig_get_project`，Master 可刷新 `bitwig_get_master`，直到 `popupBrowser.exists=true`。快照包含内容类型、smart collection、location、device、category、tag、device type、file type、creator，以及固定 64 项 results。
3. 使用 `bitwig_set_popup_browser_content_type`、`bitwig_set_popup_browser_filter` 和 `bitwig_set_popup_browser_page` 精确筛选及分页。Filter 固定窗口为 32 项，`itemBankIndex=-1` 选择 wildcard。
4. `bitwig_set_popup_browser_result` 按 index + name 选择结果；支持时可用 `bitwig_set_popup_browser_audition` 试听。
5. 刷新并确认目标结果 `selected=true` 后，调用 `bitwig_commit_popup_browser`；必须传 `confirmCommit=true`。也可调用 `bitwig_cancel_popup_browser` 无修改关闭。

所有后续操作都会重新验证最初的轨道、设备和预设上下文；Clip 导入还会重新验证 Scene 及目标槽仍为空，绝不覆盖已有 Launcher Clip。手动打开的浏览器没有桥接 context，不能被这些工具冒充接管。桥不接收任意文件路径，只能选择官方 PopupBrowser 暴露的有界结果。Commit 统一标记为 destructive、non-idempotent，因为同一入口既可导入 Clip、插入设备，也可替换并丢弃原设备状态。

轨道 Mixer 写入工具（非破坏性、幂等）：

- `bitwig_set_track_mixer`：按固定观察窗口中的 `trackIndex` 写入一个或多个 Mixer 字段；建议同时传最新快照里的 `expectedChannelId`
- `bitwig_set_track_color`：强制用 `trackIndex + expectedChannelId` 守卫写入完整 RGB 三元组；三个 normalized 分量缺一不可
- `bitwig_set_track_group_expanded`：只对精确 `channelId` 守卫的 Group 轨设置官方展开/折叠 UI 状态；拒绝普通轨道，不修改工程内容，也不改变 all-channel TrackBank 枚举
- `bitwig_navigate_track_ui`：用 `trackIndex + expectedChannelId` 在 editor/mixer 选择精确轨道，或请求 Arranger/mixer 滚动使其可见；`select_editor` / `select_mixer` 可通过下一次工程快照的 `selectedInEditor` / `selectedInMixer` 验证，`show_arranger` / `show_mixer` 没有官方可见性 observer
- `bitwig_enter_track_group`：用 `trackIndex + expectedChannelId` 验证目标仍为 Group 后调用官方 `Application.navigateIntoTrackGroup()`；已处于该层时返回幂等 no-op
- `bitwig_navigate_to_parent_track_group`：要求 fresh `shownTopLevelTrackGroup.channelId`，通过官方 `Application.navigateToParentTrackGroup()` 返回父层；身份过期或已经位于 root 时拒绝
- `bitwig_set_tracks_mixer`：一次预检并顺序写入 1–64 个不同轨道；每项强制要求 `expectedChannelId`，全部身份/值通过后才开始写入，但 API 25 没有事务，因此响应明确返回 `atomic=false`
- `bitwig_set_track_send`：用 `expectedChannelId + expectedSendName` 双重守卫写入 Send amount、enabled 和 `auto/pre/post` mode
- `bitwig_set_track_performance_routing`：用 `expectedChannelId` 守卫设置 Crossfader `A/B/AB`；Effect Track 还可设置 pre-fader routing

基础 Mixer 可写参数为 `volumeNormalized`、`panNormalized`（均为 `0..1`）、`muted`、`soloed`、`activated` 与 `armed`。Send 写入支持归一化 amount、enabled 和 AUTO/PRE/POST。请求至少要包含一个实际修改字段；类型或范围错误返回 `invalid_params`。轨道或 Send 身份守卫不匹配时返回 `invalid_state`。成功响应包含实际接受的 `channelId`、`modifiedFields` 和写入值。

轨道瞬态试听工具：

- `bitwig_audition_track_notes`：用 `trackIndex + expectedChannelId` 精确守卫可承载 Note Data 的轨道，并同时触发 1–16 个不同 pitch；每项为 `pitch=0..127` 与 `velocity=1..127`。省略 `durationMilliseconds` 时保持兼容，调用官方 `Track.playNote()`，时长由 Bitwig 决定。提供 `durationMilliseconds=250..30000` 时，桥把专用 `CursorTrack` 对准目标并固定；只有 observer 确认 cursor 存在、已 pinned 且 `channelId` 精确匹配后才调用官方 `startNote()`，到期自动用 release velocity 0 调用 `stopNote()`。任一时刻最多一个 timed session；`preparing` 阶段不会提前发 Note On，3 秒仍未就绪会安全失败并释放 cursor。
- `bitwig_stop_track_note_audition`：按 `sessionId + expectedChannelId + expectedStatus` 精确停止 timed session。停止 `preparing` 会取消尚未触发的会话；停止 `active` 会请求 Note Off；重复停止已释放或过期会话会以结构化 `invalid_state` 拒绝。该工具为非破坏性、幂等。

两种模式都不会创建 Clip、写 MIDI 内容或把工程标记为已修改；启动/重新触发声音的 `bitwig_audition_track_notes` 是非幂等。调用后可刷新 `bitwig_get_project` 读取 `trackNoteAuditionSession` 及短暂的 `playingNotesReady/playingNotes`，或读取 VU 历史确认电平活动，但这些都不是音频内容理解。

VU 历史由官方四个 `addVuMeterObserver(128, channel, peak)` callback 的最新值每 100 ms 采样一次，保留约 12 秒。每个帧和统计摘要都区分 observer 是否已完整回调；达到 127 只表示碰到 API 缩放范围上限，不能证明真实数字削波。API 不返回 dB 标定、音频样本或 loudness，因此桥固定报告 `rangeValuesAreScaledNotDecibels=true` 和 `decibelConversionSupported=false`。时间戳是扩展启动后的 monotonic 毫秒，不冒充墙上时间或音频时钟。

统一工程变化 feed 排除 VU callback，避免电平刷新持续使工程快照失效；其余工程、Transport、Groove、Master Recording、每轨 `playingNotes`、timed audition session 生命周期、selected Clip/Note 和 UI browser observer 变化会按 500 ms 合并。`projectObservationRevision` 是扩展收到的相关 observer callback 序号，`projectChangeRevision` 是已发布的合并事件序号；查询返回 `pendingObservationChanges`、buffer gap、request truncation、`nextAfterRevision` 和推荐刷新工具。试听会话与 `playingNotes` 共用 `playing_notes` 领域；事件只提示变化，调用方仍必须重新读取权威快照。

每个 Send 快照新增目标颜色、`targetIdentityReady` 与全局单调 `targetRevision`。变化 feed 包含初次观察、名称/颜色变化、Send 移除以及 TrackBank 窗口重分配事件；缓存淘汰和 revision 缺口均显式报告。该 feed 适合让模型发现 Return/Effect 轨重命名或颜色变化后刷新路由判断，但不能替代 API 未提供的完整输入/输出/Sidechain 路由图。

每条轨道还观察 `canHoldAudioData`、当前实际 monitoring、monitor mode、Crossfade A/B/AB、Effect Track pre-fader、是否选择 Note/Audio input、是否被 Solo 静音，以及 Launcher stopped/queued-for-stop。Crossfade 与 Effect pre-fader 可通过受守卫工具写入；官方文档没有列出 `monitorMode()` 的合法枚举字符串，因此当前仍只读，避免传入未经文档确认的值。`SourceSelector` 在 API 25 只能说明当前输入属于 Note 或 Audio，不能枚举或切换具体硬件/轨道/sidechain 端点。

每轨快照还返回官方 `selectedInEditor` 与 `selectedInMixer` observer 状态。轨道 UI 定位不修改工程内容、不依赖当前选择；但 `makeVisibleInArranger()` / `makeVisibleInMixer()` 只是 best-effort void 调用，因此响应固定要求刷新且不会声称滚动结果已验证。

Transport、录音与 Automation Write 工具：

- `bitwig_transport_play`：开始播放
- `bitwig_transport_continue`：在 `expectedPlaying/expectedRecording/expectedPositionBeats/expectedPlayStartPositionBeats` 与 fresh Transport 快照完全匹配、`confirmNavigation=true` 且未录音时，调用官方 `continuePlayback()`；重复调用会改变实际播放时间，因此 non-idempotent
- `bitwig_transport_restart`：用相同双层守卫调用官方 `restart()`；播放中会先停止再从最后 play-start 位置重启，停止时会开始播放，重复调用会重新触发，因此 non-idempotent
- `bitwig_transport_jump_to_play_start`：用相同守卫调用官方 `jumpToPlayStartPosition()`，不请求改变 playing 状态；目标 beat 明确且重复调用结果相同，因此 idempotent
- `bitwig_transport_stop`：停止播放
- `bitwig_transport_set_tempo`：设置 20–666 BPM
- `bitwig_transport_set_position`：跳转到非负 beat 位置
- `bitwig_set_transport`：一次幂等设置 overdub、Arranger loop、Punch enable、精确 Punch In/Out beat 边界、Metronome/预卷可听状态、播放起点、Crossfader、拍号、Fill Mode、默认 Launcher quantization，以及 Launcher 录音后动作/时间偏移；Punch 两个位置必须成对提供且 Out 严格大于 In，整个请求至少提供一个字段
- `bitwig_transport_record`：通过官方 `Transport.record()` 启动 Arranger 录音；必须传 `confirmRecord=true`，标记为 destructive、非幂等，并用 `bitwig_transport_stop` 停止
- `bitwig_start_master_recording`：在工程名和 `expectedActive=false` 均匹配后调用官方 `MasterRecorder.start()`；必须传 `confirmStart=true`，开始实时捕获 Project Master 输出，但不会自动启动 Transport
- `bitwig_stop_master_recording`：在工程名、`expectedActive=true` 和 `expectedMinimumDurationMilliseconds` 均匹配后调用官方 `MasterRecorder.stop()`；必须传 `confirmStop=true`，结束并最终确定当前录音，但不会自动停止 Transport
- `bitwig_set_automation_write`：设置 `latch/touch/write`、Arranger/Launcher write enable，或 reset overrides；启用任一写入目标必须传 `confirmAutomationWrite=true`
- `bitwig_set_recording_quantization`：设置官方录音量化网格 `OFF/1/32/1/16/1/8/1/4` 和 recorded note length quantization
- `bitwig_set_audio_engine`：激活/停用官方 Application audio engine；停用会中断音频，必须传 `confirmDeactivate=true`

通用官方 Action 工具：

- `bitwig_invoke_action`：按最新 catalog 的 action ID、名称、分类 ID/名称、menu text 五重精确身份调用官方 Action；必须同时传 `confirmInvoke=true` 与 `confirmUiContextDependent=true`

Action 的作用对象取决于当前 Bitwig UI focus，可能修改或删除工程内容，因此该通用入口统一标记为 destructive、non-idempotent。优先使用结构化专用工具；Action catalog 不等于稳定工程对象 API。

Automation Write mode 和 enable 操作本身是幂等设置，但在后续播放、录音或参数移动期间可能写入工程内容。桥不会假装提供 Controller API 25 中不存在的结构化 automation point 枚举或点级编辑。

三个 guarded Transport 导航工具会在协议预检和扩展线程官方调用前各校验一次 playing、recording、当前位置与 play-start 位置；任一字段过期返回 `invalid_state`，`expectedRecording=true` 或缺少确认返回 `invalid_params`。它们不修改工程内容，但 continue/restart 会产生时间相关的可听副作用。相对 Cue 跳转未新增工具，因为已有按 index/name/beat 精确守卫的 Cue Marker launch；`tapTempo()` 依赖多次调用的墙钟间隔，`launchFromPlayStartPosition()` 的 API 25 文档只说明 jump 而没有明确播放副作用，本桥不猜测这些语义。

完整歌曲的 Master 输出录音应按明确生命周期调用：先刷新 `bitwig_get_project` 或 `bitwig_get_master_recording`，再启动 Master Recording，单独设置播放位置并启动 Transport；录制期间轮询毫秒时长，最后先停止 Transport 或按工作流需要保持播放，再显式停止 Master Recording。Controller API 25 不返回录音文件路径、文件格式、会话 ID，也没有离线 Bounce 或 Stem 渲染控制；文件落点和格式由 Bitwig 自身管理。

受控 Arranger 录音可以先通过 `bitwig_set_transport` 同时提交 `punchInPositionBeats`、`punchOutPositionBeats`，再开启 `punchInEnabled` / `punchOutEnabled`。桥从官方 `getInPosition()` / `getOutPosition()` 观察实际区间，并在启用 Punch 前拒绝反向或零长度的当前区间。秒位置仅作为官方快照返回；写入和结构寻址继续使用 beat，避免在 Tempo 变化时产生含义不稳定的秒→拍换算。

Clip/Note 写入工具：

- `bitwig_audition_track_notes`：在写 Clip 前对精确轨道试听 1–16 音的音符或和弦；省略时长使用 Bitwig 默认播放，或提供 `durationMilliseconds=250..30000` 启动自动释放的单一 timed session；不写入工程内容
- `bitwig_stop_track_note_audition`：用会话 ID、轨道 channelId 与预期状态手动取消/释放当前 timed audition session
- `bitwig_prepare_launcher_clip`：按 `trackIndex + sceneIndex` 自动选择已有 Launcher clip，或在精确空槽创建 clip
- `bitwig_select_launcher_slot`：用 Track channelId、Scene 名称、`expectedHasContent` 和占用时的精确 Clip 名称守卫选择任意观察槽；空槽选择在 API 25 中不可观察
- `bitwig_show_launcher_slot_in_editor`：在完整 Track/Scene/Clip 组合身份匹配时，把占用槽的 MIDI/Audio Clip 显示到对应编辑器；可见性不可观察
- `bitwig_select_absolute_launcher_slot`：调用官方 `Track.selectSlot()`，按与 SceneBank 无关的 `absoluteSlotIndex` 选择已有槽。必须提交 Track channelId 与 fresh `expectedTotalSceneCount`；目标 Scene 已观察时要求精确名称，未观察时要求 `confirmUnobservedScene=true`。只改变 UI，不创建 Scene
- `bitwig_create_launcher_clip_at_or_after`：从与 Bank 无关的 `absoluteSlotIndex` 开始创建并选中新空 Clip；可选 `lengthInBeats`。必须提交 fresh `expectedTotalSceneCount`、`confirmCreate=true`、`confirmAtOrAfter=true` 和 `confirmMayCreateScene=true`
- `bitwig_record_launcher_clip_at_or_after`：在精确守卫且已 armed 的轨道上，从绝对槽开始录制新 Clip；要求相同语义确认与 Scene 数守卫，标记为 destructive、非幂等
- `bitwig_launch_scene`：按 Scene 快照名称守卫启动完整歌曲段落；可选一次性的官方 `quantization` 与 `launchMode`，或互斥的 `alternativeSettings=true` 调用官方 alternate launch
- `bitwig_launch_clip`：按 `expectedChannelId` 守卫启动单个 Launcher clip；可选 `expectedClipName` 增加精确内容身份守卫，并支持普通、显式 options 或 alternate 三种路径
- `bitwig_launch_last_track_clip`：按 `trackIndex + expectedChannelId` 调用官方 `Track.launchLastClipWithOptions()`；支持 quantization/mode，但 API 不公开最后 Clip 的身份或存在性，调用后必须刷新播放反馈
- `bitwig_release_scene_launch`：按 `sceneIndex + expectedName` 向 Scene 发送普通或 alternate 官方 pad-release 事件
- `bitwig_release_clip_launch`：按 `trackIndex + channelId + sceneIndex + clipName` 向精确 Clip 发送匹配的普通或 alternate 松开事件
- `bitwig_record_launcher_clip`：只在轨道已 armed、目标槽可证为空、channel/scene 守卫匹配且 `confirmRecord=true` 时调用官方 `ClipLauncherSlot.record()`；标记为 destructive、非幂等
- `bitwig_open_popup_browser` 的 `insert_clip` 操作：在 `trackIndex + channelId + sceneIndex + sceneName + expectedHasContent=false` 全部匹配时浏览并提交 MIDI/Audio Clip 到空 Launcher 槽；commit 后必须刷新工程验证新 Clip
- `bitwig_copy_launcher_clip`：把精确守卫的源 Clip 复制到可证为空的目标槽
- `bitwig_duplicate_launcher_clip_unspecified`：对精确守卫的源槽调用官方 `ClipLauncherSlot.duplicateClip()`；必须提交 fresh Scene 总数、`confirmDuplicate=true` 与 `confirmUnspecifiedDestination=true`。API 25 没有文档化或返回复制目标，目标重要时应使用 `bitwig_copy_launcher_clip`
- `bitwig_move_launcher_clip`：把源 Clip 移到空目标槽；会移除源内容，标记为 destructive
- `bitwig_delete_launcher_clip`：要求 track/scene/clip 全部匹配及 `confirmDelete=true`
- `bitwig_stop_track_launcher`：只对 `expectedChannelId` 守卫的单轨请求普通或 alternate Launcher stop，不影响其他轨和 Arranger transport
- `bitwig_stop_launcher`：对全工程请求普通或 alternate Launcher stop，但不停止 Arranger transport；旧的无参数调用继续有效
- `bitwig_return_all_to_arrangement`：让所有工程轨道回到 Arranger 内容，不受当前 64 轨观察窗口限制
- `bitwig_return_track_to_arrangement`：让指定轨道回到 Arranger 内容
- `bitwig_set_launcher_clip_properties`：设置名称、shuffle/accent、play/loop range、launch quantization、launch mode、launch Legato 与完整 RGB 三元组；颜色分量必须三个同时提供，API 25 已把 Legato 接口标记 deprecated 且没有公开替代项
- `bitwig_set_launcher_clip_color`：直接通过官方 Launcher Slot 地址写入 RGB；要求轨道 channelId、Scene 名称和 Clip 名称全部匹配，不需要先调用 `bitwig_prepare_launcher_clip`
- `bitwig_duplicate_launcher_clip_content`：对精确守卫且已程序化选中的 Launcher Clip 调用官方 `Clip.duplicateContent()`；复制整个 MIDI 或 Audio Clip 内容，要求 play/loop 范围、观察音符数、截断状态及 `confirmDuplicateContent=true` 全部匹配，标记为非破坏性、非幂等，完成后必须刷新快照
- `bitwig_show_selected_arranger_clip_in_editor`：对当前 selected Arranger Cursor Clip 调用官方 `Clip.showInEditor()`；要求工程名、owner Track channelId/name/position、play/loop 与 RGB 指纹全部匹配，并显式确认 API 的 Clip 身份限制。只改变 UI
- `bitwig_duplicate_selected_arranger_clip_unspecified`：对同一受守卫 selected Arranger Clip 调用官方 `Clip.duplicate()`；还要求 `confirmDuplicate=true` 与 `confirmUnspecifiedDestination=true`，因为 API 25 不提供源 Clip ID/名称/时间线位置，也不说明或返回复制目标
- `bitwig_set_selected_arranger_clip_properties`：设置当前 selected Arranger Clip 的名称、shuffle/accent、play/loop range 或完整 RGB；除基础有限身份守卫外，还复验 shuffle/accent。官方没有 Arranger Clip 名称 observer，所以命名必须额外传 `confirmNameUnobservable=true`
- `bitwig_edit_selected_arranger_clip_notes`：在 owner Track 可承载 Note Data 且工程、Track、Clip 属性、网格、观察音符数和截断状态全部匹配时，清除、移动或更新当前观察到的 Arranger 音符及全部表达字段；移动目标必须在非截断窗口中可证为空
- `bitwig_transform_selected_arranger_clip`：通过官方 `Clip.transpose(int)` / `quantize(double)` 变换 selected Arranger Clip 的全部音符；要求完整内容与 Note 窗口守卫及 `confirmTransform=true`，Quantize 使用受守卫网格并保持音符长度
- `bitwig_duplicate_selected_arranger_clip_content`：通过官方 `Clip.duplicateContent()` 复制 selected Arranger Clip 的整段 MIDI 或 Audio 内容；要求完整内容守卫和 `confirmDuplicateContent=true`，API 不返回结果范围，完成后必须刷新
- `bitwig_write_selected_arranger_clip_notes`：用与上述 Arranger Note 工具相同的工程、owner、属性和窗口守卫批量写入表达 MIDI。`writeMode=append` 要求 `notesTruncated=false`、每个目标单元可证为空且请求内无重复目标；`writeMode=replace_all` 必须传 `confirmClearAllNotes=true`，先调用官方 `Clip.clearSteps()` 再写入，并披露未观察音符也可能被清除
- `bitwig_write_selected_launcher_clip_notes`：对程序化选中的精确 Launcher Clip 批量写入表达 MIDI；要求工程名、Track index/channelId/name/position、Scene index/name、Clip name、全部可观察 play/loop/RGB/shuffle/accent/launch 属性及 Note 窗口指纹同时匹配，并在扩展线程调用官方 API 前再次复验。`append` 只写可证为空的唯一目标且不能改变网格；`replace_all` 必须确认清空，但可同时设置新的 `stepSizeBeats`
- `bitwig_edit_launcher_notes`：按当前音符快照批量清除、移动或更新已有音符；可修改 duration、normalized velocity、全部已读逐音符表达和四类 feature enable 状态，来源必须存在，移动目标必须可证为空
- `bitwig_transform_launcher_clip`：对精确守卫且已选择的 Launcher Clip 全部音符执行相对 transpose 和/或按当前网格 quantize；要求最新 step size、observed note count、truncation 状态及 `confirmTransform=true`
- `bitwig_write_note_clip`：一次调用向当前选中的 launcher 或 arranger clip 批量写入音符，并可按 `noteIndex` 稀疏附加逐音符表达

典型的无手动选择流程：

1. 调用 `bitwig_get_project`（或旧的 `bitwig_get_project_tracks`）找轨道与 pattern 坐标。
2. 调用 `bitwig_prepare_launcher_clip` 定位目标；空槽需要显式传 `createIfMissing=true`。
3. 轮询 `bitwig_get_selected_clips`，直到 `launcherExists=true` 且坐标匹配。
4. 从同一次 selected Clip 快照复制全部守卫字段，调用 `bitwig_write_selected_launcher_clip_notes`。新建/重建内容通常用 `writeMode=replace_all` 和 `confirmClearAllNotes=true`；保留现有内容时用 `append`，但目标必须可证为空。
5. 刷新 `bitwig_get_selected_clips` 读取实际音符和表达；需要局部修正时调用 `bitwig_edit_launcher_notes`。

从空工程搭建 Launcher 歌曲的建议流程：

1. `bitwig_create_track` 创建乐器/音频轨，刷新工程快照后用 `bitwig_rename_track` 和 `bitwig_set_track_mixer` 整理轨道。
2. `bitwig_create_scenes` 创建 Intro、Verse、Chorus 等段落，刷新后用 `bitwig_rename_scene` 命名，并用 `bitwig_set_scene_color` 与 `bitwig_set_launcher_clip_color` 建立段落/素材颜色语义。
3. 需要复用或重排完整段落时，先刷新得到完整 ≤128 Scene 清单，再调用对应的 Scene batch plan/execute；之后再次刷新，才继续使用新的 Scene index。
4. 对每个轨道/Scene 调用 `bitwig_prepare_launcher_clip`，再批量写入音符。
5. 用 `bitwig_launch_scene` 编排段落播放，或用 `bitwig_launch_clip` 单独触发素材；需要模拟控制器按键生命周期时，再调用对应的 release 工具。release 不是强制停止，明确停止仍使用 `bitwig_stop_launcher` 或返回 Arranger；需要现场录入时先 arm 轨道，再以 `bitwig_record_launcher_clip` 录入精确空槽。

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
  ],
  "noteExpressions": [
    {"noteIndex": 0, "chance": 0.8, "pressure": 0.6, "timbre": -0.2},
    {"noteIndex": 3, "occurrence": "fill", "repeatCount": 3, "repeatCurve": -0.5}
  ]
}
```

`noteExpressions` 是可选的，并用 `noteIndex` 指向 `notes` 中的零基 tuple。支持 release velocity、velocity spread、pan、timbre、pressure、gain、transpose、chance、occurrence、recurrence、repeat 和 muted。所有范围在写入前严格校验；recurrence 的 length/mask 必须成对提供，同一 `noteIndex` 不可重复。写入后，官方 `NoteStep` observer 会把实际音符、表达值及 chance/occurrence/recurrence/repeat enable 状态返回到 `launcherProperties.notes`。

已有 Launcher 音符的局部修改使用 `bitwig_edit_launcher_notes.updateNotes`，每项用 `startBeat + pitch + channel` 精确寻址，并至少包含一个修改字段。除上面的表达字段外，还支持 `durationBeats`、`velocityNormalized` 以及 `chanceEnabled`、`occurrenceEnabled`、`recurrenceEnabled`、`repeatEnabled`。提供 Chance/Occurrence/Recurrence/Repeat 值而省略对应 enable 字段时会自动启用；显式传 `false` 可以更新值但保持关闭。clear、move、update 之间不允许复用同一来源地址，过期音符快照返回 `invalid_state`。

整段变换使用官方 `Clip.transpose(int)` 与 `Clip.quantize(double)`。Transpose 是相对操作；Quantize 的 `0..1` amount 把全部 note starts 向 `expectedStepSizeBeats` 网格渐变，官方保证 note lengths 不变。操作覆盖整个 Clip，即使当前 Note observer 只是有界窗口，因此工具统一标记为 destructive、non-idempotent，并返回 `noteSnapshotMayBeWindowed=true`。

API 25 对 alternate Launcher 方法只描述为“alternative settings”，没有公开这些设置的精细语义；桥因此只透传明确的 `alternativeSettings=true`，不推断具体播放行为。Alternate launch 与显式 `quantization` / `launchMode` 互斥，press 与 release 应使用相同模式。`launchLastClipWithOptions()` 同样没有 last-clip ID/名称/存在性 observer，响应会明确返回不可观察，而不会把当前 SceneBank 内容猜成目标。

`Track.createNewLauncherClip()` 与 `recordNewLauncherClip()` 的官方语义都是“at or after”：遇到占用槽会继续向后找，必要时创建 Scene，void 返回值也不给出实际目标。两个绝对槽工具因此把索引上限固定为 4095，要求三项显式确认和 fresh Scene 总数，并固定返回 `actualSlotIndexObservableFromCommand=false`；调用后先刷新 `bitwig_get_selected_clips` 解析 Bitwig 新选中的目标，再刷新工程清单。它们不替代精确槽的 `bitwig_prepare_launcher_clip` / `bitwig_record_launcher_clip`。

`Track.selectSlot()` 使用同一个绝对槽坐标，但只选择已有 Scene，不具有 at-or-after 或创建语义。桥要求 `absoluteSlotIndex < expectedTotalSceneCount`；若目标在当前 128 项 SceneBank 外，只能确认其绝对位置和 Scene 总数，名称及槽内容仍不可观察。`ClipLauncherSlot.duplicateClip()` 的 API 25 文档只说明复制 Clip，没有说明目标选择、是否新增 Scene，也不返回地址；桥因此只报告源调用已接受并要求刷新工程，不推断目标。`selectAction()` / `recordAction()` 返回的是控制器硬件绑定句柄，不作为 MCP 歌曲操作暴露。

选中的 Launcher/Arranger Cursor Clip 现在都返回官方 `Clip.getTrack()` owner 快照，包括 `canHoldNoteData`。它让 Arranger 操作至少能绑定稳定 Track channelId，但 API 25 仍不给 Arranger Clip 名称、canonical ID 或时间线 placement；七个 selected Arranger 工具因此守卫 Track 名称/位置、play/loop 区间和 RGB，并强制 `confirmSelectionIdentityLimited=true`。属性/内容操作再守卫 shuffle/accent，Note 操作还守卫 step size、观察音符数和截断状态，并在真正调用官方方法的扩展线程内复验一次。这只能降低误操作概率，不能把当前 UI selection 提升为稳定工程对象地址。`Clip.duplicate()` 的目标和 `duplicateContent()` 的结果范围都不可观察，操作后必须刷新。

`startBeat` 必须对齐 `stepSizeBeats`。当前写入网格容量为 512 步，单次最多 2048 个音符；`stepSizeBeats=0.25` 时单个窗口覆盖 128 拍（32 个 4/4 小节）。选中 Launcher 与 Arranger Clip 的属性快照都返回 `noteGridStepCapacity`、`noteGridStartStep`、`noteGridEndStepExclusive`、`canScrollStepsBackwards`、`canScrollStepsForwards`、`noteGridWindowMayExcludeNotes`、`playingStep`、最多 4096 个 NoteOn 及完整逐音符表达。只要 observer 已截断或官方滚动状态表明当前窗口可能漏掉音符，`notesTruncated` 就保守地返回 true。API 25 的 `scrollToStep()` 不公开精确滚动偏移，因此桥不会把窗口伪装成可绝对寻址的任意分页。官方明确说明 `Clip.setStep()` 会覆盖同一网格单元，`Clip.clearSteps()` 会删除网格内全部音符，所以 guarded Launcher/Arranger 工具都拒绝含重复目标的请求，并把 append 与 replace_all 分为显式模式。Launcher 的 exact 地址允许 Song Workflow 不再使用旧写入入口；属性写入会成为刷新 barrier，避免随后用陈旧指纹写 Note。旧 `bitwig_write_note_clip` 仍为兼容保留，但不再用于高层歌曲工作流。

轨道清单使用官方 `TrackBankContentFilter.ALL_CHANNELS`，所以当前窗口同时包含顶层轨道和组内子轨，不依赖当前 UI 选择。每条记录同时返回兼容字段 `index` 与明确的窗口内 `observedBankIndex`，以及工程 `position`、`channelId`、`channelIndex`、轨道类型、group 展开状态和直接父轨信息。直接父轨通过官方 `Track.createParentTrack(0, 0)` 观察；顶层轨道的 `parentChannelId` 与 `parentName` 为 `null`。工程快照另通过官方 `Project.getRootTrackGroup()` / `getShownTopLevelTrackGroup()` 返回带 observer readiness 的 `rootTrackGroup` 和 `shownTopLevelTrackGroup`，因此进入 Group 或返回父 Group 后可以轮询验证 Bitwig 当前显示层级；这只改变 Arranger/mixer UI 视图，不改变 all-channel 枚举或工程内容。当 `tracksBeforeWindow` / `tracksAfterWindow` 或 `scenesBeforeWindow` / `scenesAfterWindow` 为 true 时，用两个 page 工具移动窗口，并轮询到相应 `trackScrollPosition` / `sceneScrollPosition` 等于请求值后再使用新的窗口地址。批量轨道移动和复制只在 Bank 位于 0、无窗口前后内容、无截断且观察数等于总轨数时开放；source 必须按当前 Bank 顺序升序提供，不能同时包含祖先组及其后代，也不能把目标放在 source Group 后代中。复制额外要求独立 destination 和显式确认；官方调用不返回新地址、成功状态或 Group 后代复制的明确契约。高层 Group 工具在同一完整清单上验证目标确为 Group：`start/end` 从非 source 直接子轨推导边缘锚点，`before/after` 则要求调用方提交精确 `targetChild` 四重身份且再次确认其仍是直接子轨。对应 top-level 工具只接受 `parentChannelId=null` 的推导或显式 `targetTrack` 锚点，并在第二次快照中复验；两类工具在 sources 已精确位于请求位置时只返回 no-op，否则复用同一次官方批量移动调用。

API 25 没有 `createGroupTrack`，也没有可直接寻址的空组内部 insertion point，所以桥不能结构化创建组轨或把第一条轨道插入空组。`bitwig_plan_track_grouping` / `bitwig_move_tracks_into_group` 因此只支持现有非空 Group；边缘放置若移除 sources 后找不到非 source 直接子轨，或相对放置的 `targetChild` 已移动、不是直接子轨或也在 sources 中，都会返回结构化 `invalid_state` / `invalid_params`。一次 vararg `moveTracks` 调用减少了多轨中间态，但官方接口没有声明事务、原子提交或失败回滚保证；响应因此固定返回 `officialSingleInsertionPointCall=true`、`transactionalRollbackSupported=false` 和 `emptyGroupInsertionSupported=false`，不把它宣传成跨轨事务。

当前观察容量为可滚动的 64 个 all-channel bank 项、每轨固定 128 键的非空 pitch-name 映射和官方瞬态 `playingNotes`、最多一个带完整状态/轨道身份/自动释放时间的 timed audition session、可滚动的 128 个 Launcher scenes、前 256 个 Cue Markers、每轨及 Master 各前 16 个设备、8 个 Sends、当前参数页 8 个 Remote Controls、direct parameter 的 512 项可滚动快照窗口（窗口前 64 项带格式化 display）、前 512 个 legacy preset/category/creator 项，以及选中 Launcher clip 前 4096 个 NoteOn。完整 Action catalog 同步读取并以 128 项输出分页。焦点普通轨或 Master 设备的 layer/drum-pad 各使用可滚动的 16-channel 窗口，每个 nested channel 再使用可滚动的 8-device 窗口；另一个独立 cursor 为其中一个精确 nested device 返回 8 个 Remote Controls 与同样的 512/64 direct-parameter 窗口。响应总是返回容量、总数、scroll position、窗口前后状态和截断标志，以及独立的 `scenesReady` / `cueMarkersReady`，不会把异步窗口伪装成无限同步枚举。Master 不假设存在于 TrackBank，而是用官方专用对象独立读取，并拥有独立 DeviceBank、顶层/nested CursorDevice、Remote Controls、direct-parameter/preset catalog、nested banks 与 PopupBrowser context。工程级快照另包含 Cue Volume/Mix 的 normalized/raw/display 和全工程 Solo/Mute/Arm 聚合状态。Cue Marker 快照包含 bank index、名称、beat 位置和 RGB；API 25 不提供稳定 Marker ID，因此写入同时守卫 index、名称和位置。Scene 快照包含 bank index、工程位置、名称、clip 数、RGB 与 `selectedInEditor`；每个 Launcher pattern 额外返回 RGB、selected、playing、recording 及 queued 状态。设备快照包含位置、enabled、plugin/nested/layer/drum-pad、窗口和展开区状态。轨道、Master 与 nested channel Mixer 快照包含 activated、volume/pan 的 normalized、raw 与 display 三种值，以及 muted、soloed；顶层普通轨道另有 armed 和录音/输入类型状态。Send 快照包含目标名、normalized/raw/display、pre-fader、AUTO/PRE/POST mode 和 enabled；普通轨道和 Master 都返回左右声道的 peak/RMS VU（范围 `0..127`）。

Bitwig API 25 没有遍历编曲时间线全部 clip 的接口，所以 capabilities 明确返回 `arrangerClipEnumerationSupported=false`；`launcherPatternCount` 只统计 Clip Launcher 中有内容的槽，不能代表 Arranger 中分离片段的数量。

“Piano”等语义通过轨道名、轨道类型、完整设备链、`instrumentDevices` 与设备预设名共同判断。第三方插件不一定向 Bitwig 暴露足够具体的音色名称。

`bitwig_prepare_launcher_clip`、Scene/Slot select/show 工具和绝对槽辅助方法都会改变 Bitwig 的选择或编辑器可见状态；它们消除了人工定位步骤，但不会把 UI 变化伪装成后台无副作用。Scene 选择可观察，空 Slot 选择与 show 可见性在 API 25 中不可观察。

## Bitwig TCP 协议

Bitwig `RemoteConnection` 的入站消息要求：

1. 4 字节无符号大端消息长度
2. UTF-8 JSON 消息体

Bitwig 扩展返回 UTF-8、换行分隔的 JSON。MCP 服务器会维护并复用一条 TCP 连接；连接失效时自动重连一次。

## 安全边界

当前桥接开放独立 Master Mixer/设备链/参数/预设/nested banks/PopupBrowser、每轨瞬态 `playingNotes`、单一 timed audition session、约 12 秒有界 VU 历史、Send 目标变化 feed、官方 Project Master Recording、工程 Groove、Cue/全局轨道状态、可分页轨道层级/Mixer/录音输入状态、Scene/Launcher pattern、Cue Marker、Clip 属性、现有 Launcher Note、Remote Controls、official direct parameters、完整 Application Action catalog、用户确认的持久插件 ID 与参数语义 catalog、legacy preset catalog、现代 PopupBrowser、layer/drum-pad 与嵌套设备链读取；支持受 channelId 守卫且不写工程内容的默认时长或 `250..30000` 毫秒轨道音符/和弦试听，以及 Master/全局 Groove、轨道、Scene、Cue Marker、Launcher Clip、顶层及 nested 设备链的受守卫编辑（含同一父设备内跨 chain copy/move），完整轨道清单下的一次官方调用批量移动/复制与现有非空 Group 的高层 start/end/before/after 分组、完整 ≤16 设备链快照下的一次官方调用顶层设备批量移动、单轨及预检式批量 Mixer、Send、Crossfader/Effect pre-fader、Project Cue、全局 Solo/Mute/Arm 清除、Transport、录音量化、Audio Engine、Automation Write、受守卫 Master 输出录音、顶层与 nested 设备参数、窗口、预设和 nested channel 控制，以及带逐音符表达的批量 note 写入、已有 Launcher 音符的局部清除/移动/更新、整段 transpose/quantize 和选中 Launcher MIDI/Audio Clip 的官方全内容复制。Timed audition 使用独立 pinned CursorTrack；observer 未确认目标 channelId 前不发 Note On，自动/手动 release 使用 velocity 0，且同时只允许一个 session。VU 只代表 API 0..127 缩放值，不是 dB、loudness 或音频流；`playingNotes` 只是短暂 pitch/velocity 状态，也不是音频理解；Send 目标名称+颜色不是稳定路由 ID。轨道与 Master 结构写入要求稳定 `channelId`；批量轨道移动/复制与高层 Group 工具再要求完整顺序、名称、直接父组和显式确认，高层工具还拒绝空 Group、目标自包含、祖先/后代 source 组合及无法推导直接子轨锚点的请求；相对分组额外验证 `targetChild` 仍为同一 Group 的非 source 直接子轨。批量轨道复制 non-idempotent，官方 void 调用可能 no-op，且不返回新 channelId、成功状态或 Group 后代复制保证。批量设备移动要求两端完整顺序及 index/name/preset/type 组合身份。官方 vararg 调用不保证事务回滚，轨道复制与设备移动还未文档化 vararg 顺序保证；移动操作同时守卫源和目标；删除、替换及 Browser commit 还要求对象快照和显式确认。Scene、Clip、Device 与 Cue Marker 因 API 25 没有稳定 ID，使用组合快照守卫。全内容复制还守卫 play/loop 范围、观察音符数与窗口截断状态，并要求显式确认。Master Recording 的 start/stop 使用工程名、active 状态和时长守卫，且与 Transport 分离。Undo/Redo、Arranger/Launcher 录音、通用 Action、删除、replace、Browser commit、Clip move、note edit/transform 和可清空原网格的 note 工具明确标记为 destructive；Master Recording、全内容复制、批量轨道复制和轨道试听不删除原内容，但重复调用会产生新的录音、复制或声音触发，因此 start/duplicate/copy/audition 标记为 non-idempotent；停止 timed audition 则是幂等设置型工具。桥不开放任意文件访问；API 25 仍不提供可枚举/可选择的完整轨道输入输出路由端点，因此 capabilities 中的 endpoint routing enumeration/write 保持不支持。

Scene 批量复制/移动只在 SceneBank 位于 0、总数 ≤128、无前后窗口和截断、且每个 Scene 的 index/name/clipCount/RGB 完整指纹仍匹配时开放。source 必须严格升序且不能包含 destination；execute 需要对应显式确认。复制会累积，标记为 non-idempotent；移动会检测精确 no-op，标记为 idempotent。两者都只提交一次官方 vararg insertion-point 调用，但 API 25 不返回成功、新 Scene 地址或事务回滚，也未文档化 vararg 顺序保证，因此响应固定要求刷新 `bitwig_get_project` 验证。

Group 轨还可在 Song Workflow Blueprint 声明 `groupExpanded`，强制要求 fresh `expectedChannelId`，只收敛官方 `Track.isGroupExpanded()` UI 状态；普通轨会被拒绝，展开/折叠不修改工程内容，也不影响 `ALL_CHANNELS` TrackBank 枚举。输入端点与 `monitorMode()` 继续只读，因为 API 25 没有公开完整端点选择，也没有列出 monitor mode 的合法枚举字符串。

更完整的官方能力覆盖与下一步缺口见 `OFFICIAL_API_CAPABILITIES.md`。

