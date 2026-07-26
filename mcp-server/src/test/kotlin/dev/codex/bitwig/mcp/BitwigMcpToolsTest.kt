package dev.codex.bitwig.mcp

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BitwigMcpToolsTest {
    @Test
    fun `publishes transport project and clip safety annotations`() {
        val tools = bitwigTools(BitwigBridgeClient(host = "127.0.0.1", port = 1)).map { it.tool() }
        assertEquals(185, tools.size)
        assertTrue(tools.first { it.name() == "bitwig_get_transport" }.annotations().readOnlyHint())
        assertTrue(tools.first { it.name() == "bitwig_get_groove" }.annotations().readOnlyHint())
        assertTrue(tools.first { it.name() == "bitwig_get_master_recording" }.annotations().readOnlyHint())
        assertTrue(tools.first { it.name() == "bitwig_get_project" }.annotations().readOnlyHint())
        assertTrue(tools.first { it.name() == "bitwig_get_project_tracks" }.annotations().readOnlyHint())
        listOf("bitwig_plan_song_workflow", "bitwig_verify_song_workflow").forEach { name ->
            val tool = tools.first { it.name() == name }
            assertTrue(tool.annotations().readOnlyHint())
            assertFalse(tool.annotations().destructiveHint())
            assertTrue(tool.annotations().idempotentHint())
        }
        assertTrue(tools.first { it.name() == "bitwig_get_song_workflow_runs" }.annotations().readOnlyHint())
        listOf("bitwig_plan_launcher_performance_cue", "bitwig_get_launcher_performance_runs").forEach { name ->
            val tool = tools.first { it.name() == name }
            assertTrue(tool.annotations().readOnlyHint())
            assertFalse(tool.annotations().destructiveHint())
            assertTrue(tool.annotations().idempotentHint())
        }
        val executeLauncherCue = tools.first { it.name() == "bitwig_execute_launcher_performance_cue" }
        assertFalse(executeLauncherCue.annotations().readOnlyHint())
        assertTrue(executeLauncherCue.annotations().destructiveHint())
        assertFalse(executeLauncherCue.annotations().idempotentHint())
        val executeWorkflow = tools.first { it.name() == "bitwig_execute_song_workflow_step" }
        assertFalse(executeWorkflow.annotations().readOnlyHint())
        assertTrue(executeWorkflow.annotations().destructiveHint())
        assertFalse(executeWorkflow.annotations().idempotentHint())
        assertTrue(tools.first { it.name() == "bitwig_get_master" }.annotations().readOnlyHint())
        assertTrue(tools.first { it.name() == "bitwig_get_vu_history" }.annotations().readOnlyHint())
        assertTrue(tools.first { it.name() == "bitwig_get_send_target_changes" }.annotations().readOnlyHint())
        assertTrue(tools.first { it.name() == "bitwig_get_project_changes" }.annotations().readOnlyHint())
        assertTrue(tools.first { it.name() == "bitwig_get_selected_clips" }.annotations().readOnlyHint())
        assertTrue(tools.first { it.name() == "bitwig_get_actions" }.annotations().readOnlyHint())
        assertTrue(tools.first { it.name() == "bitwig_get_plugin_catalog" }.annotations().readOnlyHint())
        assertTrue(tools.first { it.name() == "bitwig_get_parameter_semantics" }.annotations().readOnlyHint())
        assertTrue(tools.first { it.name() == "bitwig_plan_track_batch_move" }.annotations().readOnlyHint())
        assertTrue(tools.first { it.name() == "bitwig_plan_track_batch_copy" }.annotations().readOnlyHint())
        assertTrue(tools.first { it.name() == "bitwig_plan_track_grouping" }.annotations().readOnlyHint())
        assertTrue(tools.first { it.name() == "bitwig_plan_track_top_level_move" }.annotations().readOnlyHint())
        assertTrue(tools.first { it.name() == "bitwig_plan_device_batch_move" }.annotations().readOnlyHint())

        val copyTracksBatch = tools.first { it.name() == "bitwig_copy_tracks_batch" }
        assertFalse(copyTracksBatch.annotations().readOnlyHint())
        assertFalse(copyTracksBatch.annotations().destructiveHint())
        assertFalse(copyTracksBatch.annotations().idempotentHint())

        listOf("bitwig_plan_scene_batch_copy", "bitwig_plan_scene_batch_move").forEach { name ->
            val tool = tools.first { it.name() == name }
            assertTrue(tool.annotations().readOnlyHint())
            assertFalse(tool.annotations().destructiveHint())
            assertTrue(tool.annotations().idempotentHint())
        }
        val copyScenesBatch = tools.first { it.name() == "bitwig_copy_scenes_batch" }
        assertFalse(copyScenesBatch.annotations().readOnlyHint())
        assertFalse(copyScenesBatch.annotations().destructiveHint())
        assertFalse(copyScenesBatch.annotations().idempotentHint())
        val moveScenesBatch = tools.first { it.name() == "bitwig_move_scenes_batch" }
        assertFalse(moveScenesBatch.annotations().readOnlyHint())
        assertFalse(moveScenesBatch.annotations().destructiveHint())
        assertTrue(moveScenesBatch.annotations().idempotentHint())

        val prepareClip = tools.first { it.name() == "bitwig_prepare_launcher_clip" }
        assertFalse(prepareClip.annotations().readOnlyHint())
        assertFalse(prepareClip.annotations().destructiveHint())
        assertTrue(prepareClip.annotations().idempotentHint())

        val mixerWrite = tools.first { it.name() == "bitwig_set_track_mixer" }
        assertFalse(mixerWrite.annotations().readOnlyHint())
        assertFalse(mixerWrite.annotations().destructiveHint())
        assertTrue(mixerWrite.annotations().idempotentHint())

        val trackAudition = tools.first { it.name() == "bitwig_audition_track_notes" }
        assertFalse(trackAudition.annotations().readOnlyHint())
        assertFalse(trackAudition.annotations().destructiveHint())
        assertFalse(trackAudition.annotations().idempotentHint())

        val stopTrackAudition = tools.first { it.name() == "bitwig_stop_track_note_audition" }
        assertFalse(stopTrackAudition.annotations().readOnlyHint())
        assertFalse(stopTrackAudition.annotations().destructiveHint())
        assertTrue(stopTrackAudition.annotations().idempotentHint())

        listOf("bitwig_release_scene_launch", "bitwig_release_clip_launch").forEach { name ->
            val tool = tools.first { it.name() == name }
            assertFalse(tool.annotations().readOnlyHint())
            assertFalse(tool.annotations().destructiveHint())
            assertFalse(tool.annotations().idempotentHint())
        }

        val sendWrite = tools.first { it.name() == "bitwig_set_track_send" }
        assertFalse(sendWrite.annotations().readOnlyHint())
        assertFalse(sendWrite.annotations().destructiveHint())
        assertTrue(sendWrite.annotations().idempotentHint())

        val deviceInsert = tools.first { it.name() == "bitwig_insert_device" }
        assertFalse(deviceInsert.annotations().readOnlyHint())
        assertFalse(deviceInsert.annotations().destructiveHint())
        assertFalse(deviceInsert.annotations().idempotentHint())

        listOf(
            "bitwig_focus_device_parameters", "bitwig_set_device_remote_control",
            "bitwig_set_device_direct_parameter", "bitwig_set_device_preset_filter", "bitwig_load_device_preset",
            "bitwig_set_device_direct_parameter_page", "bitwig_set_device_ui",
            "bitwig_set_device_nested_bank_page",
            "bitwig_set_device_nested_device_page",
            "bitwig_set_device_nested_channel_mixer",
            "bitwig_set_nested_device_enabled",
            "bitwig_focus_nested_device_parameters", "bitwig_set_nested_device_remote_control",
            "bitwig_set_nested_device_direct_parameter",
            "bitwig_set_nested_device_direct_parameter_page",
            "bitwig_set_nested_device_preset_filter", "bitwig_load_nested_device_preset",
            "bitwig_set_device_active_chain", "bitwig_set_nested_device_active_chain",
            "bitwig_set_nested_device_ui",
            "bitwig_open_popup_browser", "bitwig_set_popup_browser_content_type",
            "bitwig_set_popup_browser_filter", "bitwig_set_popup_browser_page",
            "bitwig_set_popup_browser_result", "bitwig_set_popup_browser_audition",
            "bitwig_cancel_popup_browser",
            "bitwig_set_tracks_mixer", "bitwig_set_recording_quantization", "bitwig_set_audio_engine",
            "bitwig_set_track_page", "bitwig_set_scene_page",
            "bitwig_set_project_cue", "bitwig_clear_project_track_states",
            "bitwig_set_groove", "bitwig_return_all_to_arrangement",
            "bitwig_set_track_performance_routing",
            "bitwig_set_master_mixer", "bitwig_set_track_color", "bitwig_set_track_group_expanded",
            "bitwig_navigate_track_ui", "bitwig_enter_track_group",
            "bitwig_navigate_to_parent_track_group", "bitwig_set_master_color",
            "bitwig_set_scene_color", "bitwig_set_launcher_clip_color",
            "bitwig_focus_master_device_parameters", "bitwig_set_master_device_remote_control",
            "bitwig_set_master_device_direct_parameter", "bitwig_set_master_device_direct_parameter_page",
            "bitwig_set_master_device_enabled", "bitwig_set_master_device_ui",
            "bitwig_stop_master_recording",
            "bitwig_upsert_plugin_catalog_entry",
            "bitwig_upsert_parameter_semantic",
            "bitwig_move_tracks_batch",
            "bitwig_move_tracks_into_group",
            "bitwig_move_tracks_to_top_level",
            "bitwig_move_devices_batch",
            "bitwig_select_scene_in_editor", "bitwig_show_scene_in_editor",
            "bitwig_select_launcher_slot", "bitwig_show_launcher_slot_in_editor",
            "bitwig_select_absolute_launcher_slot",
            "bitwig_show_selected_arranger_clip_in_editor",
            "bitwig_set_selected_arranger_clip_properties",
        ).forEach { name ->
            val tool = tools.first { it.name() == name }
            assertFalse(tool.annotations().readOnlyHint())
            assertFalse(tool.annotations().destructiveHint())
            assertTrue(tool.annotations().idempotentHint())
        }

        val transportSettings = tools.first { it.name() == "bitwig_set_transport" }
        assertFalse(transportSettings.annotations().readOnlyHint())
        assertFalse(transportSettings.annotations().destructiveHint())
        assertTrue(transportSettings.annotations().idempotentHint())

        val automationWrite = tools.first { it.name() == "bitwig_set_automation_write" }
        assertFalse(automationWrite.annotations().readOnlyHint())
        assertFalse(automationWrite.annotations().destructiveHint())
        assertTrue(automationWrite.annotations().idempotentHint())

        listOf("bitwig_project_undo", "bitwig_project_redo").forEach { name ->
            val tool = tools.first { it.name() == name }
            assertFalse(tool.annotations().readOnlyHint())
            assertTrue(tool.annotations().destructiveHint())
            assertFalse(tool.annotations().idempotentHint())
        }

        listOf(
            "bitwig_manage_device_remote_control_automation",
            "bitwig_manage_master_device_remote_control_automation",
            "bitwig_manage_nested_device_remote_control_automation",
        ).forEach { name ->
            val tool = tools.first { it.name() == name }
            assertFalse(tool.annotations().readOnlyHint())
            assertTrue(tool.annotations().destructiveHint())
            assertFalse(tool.annotations().idempotentHint())
        }

        listOf(
            "bitwig_create_track", "bitwig_duplicate_track", "bitwig_create_scenes", "bitwig_duplicate_scene",
            "bitwig_launch_scene", "bitwig_launch_clip", "bitwig_launch_last_track_clip",
            "bitwig_copy_launcher_clip",
            "bitwig_duplicate_device", "bitwig_move_device", "bitwig_create_cue_marker",
            "bitwig_launch_cue_marker", "bitwig_insert_nested_device",
            "bitwig_duplicate_nested_device", "bitwig_move_nested_device",
            "bitwig_copy_nested_device_to_chain",
            "bitwig_copy_device_to_chain",
            "bitwig_create_scene_from_playing_clips",
            "bitwig_insert_master_device", "bitwig_duplicate_master_device", "bitwig_move_master_device",
            "bitwig_duplicate_launcher_clip_content",
            "bitwig_duplicate_launcher_clip_unspecified",
            "bitwig_duplicate_selected_arranger_clip_unspecified",
            "bitwig_duplicate_selected_arranger_clip_content",
            "bitwig_start_master_recording",
            "bitwig_create_launcher_clip_at_or_after",
        )
            .forEach { name ->
                val tool = tools.first { it.name() == name }
                assertFalse(tool.annotations().readOnlyHint())
                assertFalse(tool.annotations().destructiveHint())
                assertFalse(tool.annotations().idempotentHint())
            }

        listOf(
            "bitwig_rename_track", "bitwig_move_track", "bitwig_rename_scene", "bitwig_move_scene",
            "bitwig_stop_launcher", "bitwig_stop_track_launcher", "bitwig_return_track_to_arrangement",
            "bitwig_set_launcher_clip_properties", "bitwig_set_device_enabled",
            "bitwig_rename_cue_marker", "bitwig_move_cue_marker",
        )
            .forEach { name ->
                val tool = tools.first { it.name() == name }
                assertFalse(tool.annotations().readOnlyHint())
                assertFalse(tool.annotations().destructiveHint())
                assertTrue(tool.annotations().idempotentHint())
            }

        val deleteTrack = tools.first { it.name() == "bitwig_delete_track" }
        assertFalse(deleteTrack.annotations().readOnlyHint())
        assertTrue(deleteTrack.annotations().destructiveHint())
        assertFalse(deleteTrack.annotations().idempotentHint())

        val deleteScene = tools.first { it.name() == "bitwig_delete_scene" }
        assertFalse(deleteScene.annotations().readOnlyHint())
        assertTrue(deleteScene.annotations().destructiveHint())
        assertFalse(deleteScene.annotations().idempotentHint())

        listOf(
            "bitwig_transport_record", "bitwig_record_launcher_clip",
            "bitwig_record_launcher_clip_at_or_after", "bitwig_delete_cue_marker",
        ).forEach { name ->
            val tool = tools.first { it.name() == name }
            assertFalse(tool.annotations().readOnlyHint())
            assertTrue(tool.annotations().destructiveHint())
            assertFalse(tool.annotations().idempotentHint())
        }

        val invokeAction = tools.first { it.name() == "bitwig_invoke_action" }
        assertFalse(invokeAction.annotations().readOnlyHint())
        assertTrue(invokeAction.annotations().destructiveHint())
        assertFalse(invokeAction.annotations().idempotentHint())

        val removeCatalogEntry = tools.first { it.name() == "bitwig_remove_plugin_catalog_entry" }
        assertFalse(removeCatalogEntry.annotations().readOnlyHint())
        assertTrue(removeCatalogEntry.annotations().destructiveHint())
        assertTrue(removeCatalogEntry.annotations().idempotentHint())

        val removeParameterSemantic = tools.first { it.name() == "bitwig_remove_parameter_semantic" }
        assertFalse(removeParameterSemantic.annotations().readOnlyHint())
        assertTrue(removeParameterSemantic.annotations().destructiveHint())
        assertTrue(removeParameterSemantic.annotations().idempotentHint())

        listOf(
            "bitwig_move_launcher_clip", "bitwig_delete_launcher_clip", "bitwig_edit_launcher_notes",
            "bitwig_edit_selected_arranger_clip_notes",
            "bitwig_delete_device", "bitwig_replace_device",
            "bitwig_replace_nested_device", "bitwig_delete_nested_device",
            "bitwig_move_nested_device_to_chain",
            "bitwig_move_device_to_chain",
            "bitwig_commit_popup_browser",
            "bitwig_transform_launcher_clip",
            "bitwig_transform_selected_arranger_clip",
            "bitwig_write_selected_launcher_clip_notes",
            "bitwig_write_selected_arranger_clip_notes",
            "bitwig_replace_master_device", "bitwig_delete_master_device",
        ).forEach { name ->
            val tool = tools.first { it.name() == name }
            assertFalse(tool.annotations().readOnlyHint())
            assertTrue(tool.annotations().destructiveHint())
            assertFalse(tool.annotations().idempotentHint())
        }

        listOf(
            "bitwig_transport_play", "bitwig_transport_stop", "bitwig_transport_set_tempo",
            "bitwig_transport_set_position", "bitwig_transport_jump_to_play_start",
        ).forEach { name ->
            val tool = tools.first { it.name() == name }
            assertFalse(tool.annotations().readOnlyHint())
            assertFalse(tool.annotations().destructiveHint())
            assertTrue(tool.annotations().idempotentHint())
        }
        listOf("bitwig_transport_continue", "bitwig_transport_restart").forEach { name ->
            val tool = tools.first { it.name() == name }
            assertFalse(tool.annotations().readOnlyHint())
            assertFalse(tool.annotations().destructiveHint())
            assertFalse(tool.annotations().idempotentHint())
        }

        val clipWrite = tools.first { it.name() == "bitwig_write_note_clip" }
        assertFalse(clipWrite.annotations().readOnlyHint())
        assertTrue(clipWrite.annotations().destructiveHint())
        assertTrue(clipWrite.annotations().idempotentHint())

        assertTrue(tools.any { it.name() == "bitwig_get_project_tracks" })
    }

    @Test
    @Suppress("UNCHECKED_CAST")
    fun `publishes launcher target and compact note schemas`() {
        val tools = bitwigTools(BitwigBridgeClient(host = "127.0.0.1", port = 1)).map { it.tool() }
        val tempo = tools.first { it.name() == "bitwig_transport_set_tempo" }
        val vuHistory = tools.first { it.name() == "bitwig_get_vu_history" }
        val vuProperties = vuHistory.inputSchema()["properties"] as Map<String, Any>
        assertEquals(120, (vuProperties.getValue("maximumFrames") as Map<String, Any>)["maximum"])
        assertEquals(20, (vuProperties.getValue("maximumFrames") as Map<String, Any>)["default"])
        assertEquals(64, (vuProperties.getValue("trackChannelIds") as Map<String, Any>)["maxItems"])
        assertEquals(true, (vuProperties.getValue("trackChannelIds") as Map<String, Any>)["uniqueItems"])

        val sendTargetChanges = tools.first { it.name() == "bitwig_get_send_target_changes" }
        val sendTargetProperties = sendTargetChanges.inputSchema()["properties"] as Map<String, Any>
        assertEquals(
            256,
            (sendTargetProperties.getValue("maximumChanges") as Map<String, Any>)["maximum"],
        )
        assertEquals(
            true,
            (sendTargetProperties.getValue("includeInitialObservations") as Map<String, Any>)["default"],
        )
        val projectChanges = tools.first { it.name() == "bitwig_get_project_changes" }
        val projectChangeProperties = projectChanges.inputSchema()["properties"] as Map<String, Any>
        assertEquals(
            256,
            (projectChangeProperties.getValue("maximumChanges") as Map<String, Any>)["maximum"],
        )
        assertEquals(
            true,
            (projectChangeProperties.getValue("includeBaseline") as Map<String, Any>)["default"],
        )
        val projectChangeDomains = projectChangeProperties.getValue("domains") as Map<String, Any>
        assertEquals(14, projectChangeDomains["maxItems"])
        assertEquals(true, projectChangeDomains["uniqueItems"])
        val domainItems = projectChangeDomains.getValue("items") as Map<String, Any>
        assertTrue((domainItems.getValue("enum") as List<String>).contains("selected_clips"))
        assertTrue((domainItems.getValue("enum") as List<String>).contains("playing_notes"))
        val catalogUpsert = tools.first { it.name() == "bitwig_upsert_plugin_catalog_entry" }
        assertEquals(
            listOf("alias", "provider", "deviceId", "displayName", "confirmInstalled"),
            catalogUpsert.inputSchema()["required"],
        )
        val catalogUpsertProperties = catalogUpsert.inputSchema()["properties"] as Map<String, Any>
        assertEquals(true, (catalogUpsertProperties.getValue("confirmInstalled") as Map<String, Any>)["const"])
        assertEquals(
            listOf("bitwig", "vst2", "vst3", "clap"),
            (catalogUpsertProperties.getValue("provider") as Map<String, Any>)["enum"],
        )
        val catalogRemove = tools.first { it.name() == "bitwig_remove_plugin_catalog_entry" }
        assertEquals(
            listOf("alias", "expectedProvider", "expectedDeviceId", "confirmRemove"),
            catalogRemove.inputSchema()["required"],
        )
        val catalogRemoveProperties = catalogRemove.inputSchema()["properties"] as Map<String, Any>
        assertEquals(true, (catalogRemoveProperties.getValue("confirmRemove") as Map<String, Any>)["const"])

        val semanticUpsert = tools.first { it.name() == "bitwig_upsert_parameter_semantic" }
        assertEquals(
            listOf(
                "alias", "pluginCatalogAlias", "expectedDeviceName", "parameterIndex", "parameterId",
                "parameterName", "semanticRole", "valueKind", "confirmObserved",
            ),
            semanticUpsert.inputSchema()["required"],
        )
        val semanticUpsertProperties = semanticUpsert.inputSchema()["properties"] as Map<String, Any>
        assertEquals(true, (semanticUpsertProperties.getValue("confirmObserved") as Map<String, Any>)["const"])
        assertEquals(
            listOf("continuous", "bipolar", "toggle", "enum", "integer", "unknown"),
            (semanticUpsertProperties.getValue("valueKind") as Map<String, Any>)["enum"],
        )
        assertEquals(0.0, (semanticUpsertProperties.getValue("minimumNormalized") as Map<String, Any>)["minimum"])
        assertEquals(1.0, (semanticUpsertProperties.getValue("maximumNormalized") as Map<String, Any>)["maximum"])

        val semanticRemove = tools.first { it.name() == "bitwig_remove_parameter_semantic" }
        assertEquals(
            listOf("alias", "expectedPluginCatalogAlias", "expectedParameterId", "confirmRemove"),
            semanticRemove.inputSchema()["required"],
        )
        val semanticRemoveProperties = semanticRemove.inputSchema()["properties"] as Map<String, Any>
        assertEquals(true, (semanticRemoveProperties.getValue("confirmRemove") as Map<String, Any>)["const"])

        listOf(
            "bitwig_set_device_direct_parameter",
            "bitwig_set_master_device_direct_parameter",
            "bitwig_set_nested_device_direct_parameter",
        ).forEach { toolName ->
            val schema = tools.first { it.name() == toolName }.inputSchema()
            val properties = schema["properties"] as Map<String, Any>
            assertTrue(properties.containsKey("parameterSemanticAlias"))
            assertEquals(2, (schema["oneOf"] as List<Map<String, Any>>).size)
            val required = schema["required"] as List<String>
            assertFalse("parameterIndex" in required)
            assertFalse("expectedParameterId" in required)
            assertFalse("expectedParameterName" in required)
            assertFalse("parameterSemanticAlias" in required)
            assertTrue("valueNormalized" in required)
        }

        listOf(
            "bitwig_insert_master_device", "bitwig_replace_master_device",
            "bitwig_insert_device", "bitwig_replace_device",
            "bitwig_insert_nested_device", "bitwig_replace_nested_device",
        ).forEach { toolName ->
            val schema = tools.first { it.name() == toolName }.inputSchema()
            val properties = schema["properties"] as Map<String, Any>
            assertTrue(properties.keys.containsAll(listOf("provider", "deviceId", "catalogAlias")))
            assertEquals(2, (schema["oneOf"] as List<Map<String, Any>>).size)
            val required = schema["required"] as List<String>
            assertFalse("provider" in required)
            assertFalse("deviceId" in required)
            assertFalse("catalogAlias" in required)
        }
        assertEquals(listOf("bpm"), tempo.inputSchema()["required"])

        val prepareClip = tools.first { it.name() == "bitwig_prepare_launcher_clip" }
        assertEquals(listOf("trackIndex", "sceneIndex"), prepareClip.inputSchema()["required"])
        val prepareProperties = prepareClip.inputSchema()["properties"] as Map<String, Any>
        assertEquals(63, (prepareProperties.getValue("trackIndex") as Map<String, Any>)["maximum"])
        assertEquals(127, (prepareProperties.getValue("sceneIndex") as Map<String, Any>)["maximum"])

        listOf("bitwig_select_scene_in_editor", "bitwig_show_scene_in_editor").forEach { name ->
            val schema = tools.first { it.name() == name }.inputSchema()
            assertEquals(listOf("sceneIndex", "expectedName"), schema["required"])
            assertEquals(false, schema["additionalProperties"])
        }
        val selectSlot = tools.first { it.name() == "bitwig_select_launcher_slot" }.inputSchema()
        assertEquals(
            listOf(
                "trackIndex", "expectedChannelId", "sceneIndex", "expectedSceneName",
                "expectedHasContent",
            ),
            selectSlot["required"],
        )
        assertEquals(1, (selectSlot["allOf"] as List<Map<String, Any>>).size)
        val showSlot = tools.first { it.name() == "bitwig_show_launcher_slot_in_editor" }.inputSchema()
        assertEquals(
            listOf(
                "trackIndex", "expectedChannelId", "sceneIndex", "expectedSceneName",
                "expectedHasContent", "expectedClipName",
            ),
            showSlot["required"],
        )
        val showSlotProperties = showSlot["properties"] as Map<String, Any>
        assertEquals(
            true,
            (showSlotProperties.getValue("expectedHasContent") as Map<String, Any>)["const"],
        )

        val createAtOrAfter = tools.first {
            it.name() == "bitwig_create_launcher_clip_at_or_after"
        }.inputSchema()
        val createAtOrAfterProperties = createAtOrAfter["properties"] as Map<String, Any>
        assertEquals(
            listOf(
                "trackIndex", "expectedChannelId", "absoluteSlotIndex", "expectedTotalSceneCount",
                "confirmCreate", "confirmAtOrAfter", "confirmMayCreateScene",
            ),
            createAtOrAfter["required"],
        )
        assertEquals(
            4_095,
            (createAtOrAfterProperties.getValue("absoluteSlotIndex") as Map<String, Any>)["maximum"],
        )
        assertEquals(
            1_024,
            (createAtOrAfterProperties.getValue("lengthInBeats") as Map<String, Any>)["maximum"],
        )
        listOf("confirmCreate", "confirmAtOrAfter", "confirmMayCreateScene").forEach { field ->
            assertEquals(true, (createAtOrAfterProperties.getValue(field) as Map<String, Any>)["const"])
        }
        val recordAtOrAfter = tools.first {
            it.name() == "bitwig_record_launcher_clip_at_or_after"
        }.inputSchema()
        val recordAtOrAfterProperties = recordAtOrAfter["properties"] as Map<String, Any>
        assertFalse(recordAtOrAfterProperties.containsKey("lengthInBeats"))
        assertEquals(
            true,
            (recordAtOrAfterProperties.getValue("confirmRecord") as Map<String, Any>)["const"],
        )

        val selectAbsoluteSlot = tools.first {
            it.name() == "bitwig_select_absolute_launcher_slot"
        }.inputSchema()
        assertEquals(
            listOf("trackIndex", "expectedChannelId", "absoluteSlotIndex", "expectedTotalSceneCount"),
            selectAbsoluteSlot["required"],
        )
        val selectAbsoluteSlotProperties = selectAbsoluteSlot["properties"] as Map<String, Any>
        assertEquals(
            4_095,
            (selectAbsoluteSlotProperties.getValue("absoluteSlotIndex") as Map<String, Any>)["maximum"],
        )
        assertEquals(
            1,
            (selectAbsoluteSlotProperties.getValue("expectedTotalSceneCount") as Map<String, Any>)["minimum"],
        )
        assertEquals(
            true,
            (selectAbsoluteSlotProperties.getValue("confirmUnobservedScene") as Map<String, Any>)["const"],
        )

        val duplicateUnspecified = tools.first {
            it.name() == "bitwig_duplicate_launcher_clip_unspecified"
        }.inputSchema()
        assertEquals(
            listOf(
                "trackIndex", "expectedChannelId", "sceneIndex", "expectedSceneName", "expectedClipName",
                "expectedTotalSceneCount", "confirmDuplicate", "confirmUnspecifiedDestination",
            ),
            duplicateUnspecified["required"],
        )
        val duplicateUnspecifiedProperties = duplicateUnspecified["properties"] as Map<String, Any>
        assertEquals(
            true,
            (duplicateUnspecifiedProperties.getValue("confirmDuplicate") as Map<String, Any>)["const"],
        )
        assertEquals(
            true,
            (duplicateUnspecifiedProperties.getValue("confirmUnspecifiedDestination") as Map<String, Any>)["const"],
        )

        val arrangerShow = tools.first {
            it.name() == "bitwig_show_selected_arranger_clip_in_editor"
        }.inputSchema()
        val arrangerGuardFields = listOf(
            "expectedProjectName", "expectedTrackChannelId", "expectedTrackName", "expectedTrackPosition",
            "expectedPlayStartBeats", "expectedPlayStopBeats", "expectedLoopEnabled",
            "expectedLoopStartBeats", "expectedLoopLengthBeats", "expectedColorRed", "expectedColorGreen",
            "expectedColorBlue", "confirmSelectionIdentityLimited",
        )
        assertEquals(arrangerGuardFields, arrangerShow["required"])
        val arrangerShowProperties = arrangerShow["properties"] as Map<String, Any>
        assertEquals(
            true,
            (arrangerShowProperties.getValue("confirmSelectionIdentityLimited") as Map<String, Any>)["const"],
        )
        assertEquals(
            -1,
            (arrangerShowProperties.getValue("expectedTrackPosition") as Map<String, Any>)["minimum"],
        )
        assertEquals(
            1.0,
            (arrangerShowProperties.getValue("expectedColorBlue") as Map<String, Any>)["maximum"],
        )

        val arrangerDuplicate = tools.first {
            it.name() == "bitwig_duplicate_selected_arranger_clip_unspecified"
        }.inputSchema()
        assertEquals(
            arrangerGuardFields + listOf("confirmDuplicate", "confirmUnspecifiedDestination"),
            arrangerDuplicate["required"],
        )
        val arrangerDuplicateProperties = arrangerDuplicate["properties"] as Map<String, Any>
        listOf("confirmSelectionIdentityLimited", "confirmDuplicate", "confirmUnspecifiedDestination")
            .forEach { field ->
                assertEquals(
                    true,
                    (arrangerDuplicateProperties.getValue(field) as Map<String, Any>)["const"],
                )
            }

        val arrangerContentGuardFields = arrangerGuardFields +
            listOf("expectedShuffleEnabled", "expectedAccentNormalized")
        val arrangerNoteGuardFields = arrangerContentGuardFields + listOf(
            "expectedNoteGridStepSizeBeats", "expectedObservedNoteCount", "expectedNotesTruncated",
        )
        val arrangerProperties = tools.first {
            it.name() == "bitwig_set_selected_arranger_clip_properties"
        }.inputSchema()
        assertEquals(arrangerContentGuardFields, arrangerProperties["required"])
        assertEquals(11, (arrangerProperties["anyOf"] as List<Map<String, Any>>).size)
        val arrangerPropertySchemas = arrangerProperties["properties"] as Map<String, Any>
        assertEquals(
            true,
            (arrangerPropertySchemas.getValue("confirmNameUnobservable") as Map<String, Any>)["const"],
        )
        val arrangerPropertyDependencies = arrangerProperties["dependentRequired"] as Map<String, List<String>>
        assertEquals(listOf("confirmNameUnobservable"), arrangerPropertyDependencies.getValue("name"))
        assertEquals(
            listOf("colorGreen", "colorBlue"),
            arrangerPropertyDependencies.getValue("colorRed"),
        )

        val arrangerEdit = tools.first {
            it.name() == "bitwig_edit_selected_arranger_clip_notes"
        }.inputSchema()
        assertEquals(arrangerNoteGuardFields, arrangerEdit["required"])
        assertEquals(3, (arrangerEdit["anyOf"] as List<Map<String, Any>>).size)
        val arrangerEditProperties = arrangerEdit["properties"] as Map<String, Any>
        assertEquals(2_048, (arrangerEditProperties.getValue("updateNotes") as Map<String, Any>)["maxItems"])

        val arrangerTransform = tools.first {
            it.name() == "bitwig_transform_selected_arranger_clip"
        }.inputSchema()
        assertEquals(arrangerNoteGuardFields + "confirmTransform", arrangerTransform["required"])
        assertEquals(2, (arrangerTransform["anyOf"] as List<Map<String, Any>>).size)
        val arrangerTransformProperties = arrangerTransform["properties"] as Map<String, Any>
        assertEquals(
            true,
            (arrangerTransformProperties.getValue("confirmTransform") as Map<String, Any>)["const"],
        )
        assertEquals(
            4_096,
            (arrangerTransformProperties.getValue("expectedObservedNoteCount") as Map<String, Any>)["maximum"],
        )

        val arrangerDuplicateContent = tools.first {
            it.name() == "bitwig_duplicate_selected_arranger_clip_content"
        }.inputSchema()
        assertEquals(
            arrangerContentGuardFields + "confirmDuplicateContent",
            arrangerDuplicateContent["required"],
        )
        val arrangerDuplicateContentProperties = arrangerDuplicateContent["properties"] as Map<String, Any>
        assertEquals(
            true,
            (arrangerDuplicateContentProperties.getValue("confirmDuplicateContent") as Map<String, Any>)["const"],
        )

        val arrangerNoteWrite = tools.first {
            it.name() == "bitwig_write_selected_arranger_clip_notes"
        }.inputSchema()
        assertEquals(arrangerNoteGuardFields + listOf("writeMode", "notes"), arrangerNoteWrite["required"])
        assertEquals(2, (arrangerNoteWrite["oneOf"] as List<Map<String, Any>>).size)
        val arrangerNoteWriteProperties = arrangerNoteWrite["properties"] as Map<String, Any>
        assertEquals(
            listOf("append", "replace_all"),
            (arrangerNoteWriteProperties.getValue("writeMode") as Map<String, Any>)["enum"],
        )
        assertEquals(
            true,
            (arrangerNoteWriteProperties.getValue("confirmClearAllNotes") as Map<String, Any>)["const"],
        )
        assertEquals(2_048, (arrangerNoteWriteProperties.getValue("notes") as Map<String, Any>)["maxItems"])
        assertFalse(arrangerNoteWriteProperties.containsKey("target"))
        assertFalse(arrangerNoteWriteProperties.containsKey("stepSizeBeats"))
        assertFalse(arrangerNoteWriteProperties.containsKey("replaceExisting"))

        val clipProperties = tools.first { it.name() == "bitwig_set_launcher_clip_properties" }
        assertEquals(
            listOf("trackIndex", "expectedChannelId", "sceneIndex", "expectedSceneName", "expectedClipName"),
            clipProperties.inputSchema()["required"],
        )
        assertEquals(15, (clipProperties.inputSchema()["anyOf"] as List<Map<String, Any>>).size)
        val clipPropertySchemas = clipProperties.inputSchema()["properties"] as Map<String, Any>
        assertEquals(
            listOf("default", "none", "8", "4", "2", "1", "1/2", "1/4", "1/8", "1/16"),
            (clipPropertySchemas.getValue("launchQuantization") as Map<String, Any>)["enum"],
        )
        assertEquals(
            listOf("default", "from_start", "continue_or_from_start", "continue_or_synced", "synced"),
            (clipPropertySchemas.getValue("launchMode") as Map<String, Any>)["enum"],
        )
        assertEquals("boolean", (clipPropertySchemas.getValue("launchLegato") as Map<String, Any>)["type"])
        assertEquals(1.0, (clipPropertySchemas.getValue("colorBlue") as Map<String, Any>)["maximum"])
        val colorDependencies = clipProperties.inputSchema()["dependentRequired"] as Map<String, List<String>>
        assertEquals(listOf("colorGreen", "colorBlue"), colorDependencies.getValue("colorRed"))

        val launcherNoteWrite = tools.first {
            it.name() == "bitwig_write_selected_launcher_clip_notes"
        }.inputSchema()
        val launcherWriteRequired = listOf(
            "expectedProjectName", "trackIndex", "expectedChannelId", "expectedTrackName",
            "expectedTrackPosition", "sceneIndex", "expectedSceneName", "expectedClipName",
            "expectedPlayStartBeats", "expectedPlayStopBeats", "expectedLoopEnabled",
            "expectedLoopStartBeats", "expectedLoopLengthBeats", "expectedColorRed", "expectedColorGreen",
            "expectedColorBlue", "expectedShuffleEnabled", "expectedAccentNormalized",
            "expectedLaunchQuantization", "expectedUseLoopStartAsQuantizationReference", "expectedLaunchLegato",
            "expectedLaunchMode", "expectedNoteGridStepSizeBeats", "expectedObservedNoteCount",
            "expectedNotesTruncated", "stepSizeBeats", "writeMode", "notes",
        )
        assertEquals(launcherWriteRequired, launcherNoteWrite["required"])
        assertEquals(2, (launcherNoteWrite["oneOf"] as List<Map<String, Any>>).size)
        val launcherWriteProperties = launcherNoteWrite["properties"] as Map<String, Any>
        assertEquals(
            listOf("append", "replace_all"),
            (launcherWriteProperties.getValue("writeMode") as Map<String, Any>)["enum"],
        )
        assertEquals(
            true,
            (launcherWriteProperties.getValue("confirmClearAllNotes") as Map<String, Any>)["const"],
        )
        assertEquals(2_048, (launcherWriteProperties.getValue("notes") as Map<String, Any>)["maxItems"])
        assertEquals(4_096, (launcherWriteProperties.getValue("expectedObservedNoteCount") as Map<String, Any>)["maximum"])
        assertFalse(launcherWriteProperties.containsKey("target"))
        assertFalse(launcherWriteProperties.containsKey("replaceExisting"))

        val editNotes = tools.first { it.name() == "bitwig_edit_launcher_notes" }
        assertEquals(
            listOf(
                "trackIndex", "expectedChannelId", "sceneIndex", "expectedSceneName", "expectedClipName",
                "stepSizeBeats",
            ),
            editNotes.inputSchema()["required"],
        )
        assertEquals(3, (editNotes.inputSchema()["anyOf"] as List<Map<String, Any>>).size)
        val editProperties = editNotes.inputSchema()["properties"] as Map<String, Any>
        val clearNotes = editProperties.getValue("clearNotes") as Map<String, Any>
        assertEquals(2_048, clearNotes["maxItems"])
        val clearItem = clearNotes.getValue("items") as Map<String, Any>
        assertEquals(listOf("startBeat", "pitch"), clearItem["required"])
        val moveNotes = editProperties.getValue("moveNotes") as Map<String, Any>
        val moveItem = moveNotes.getValue("items") as Map<String, Any>
        assertEquals(
            listOf("sourceStartBeat", "sourcePitch", "destinationStartBeat", "destinationPitch"),
            moveItem["required"],
        )
        val updateNotes = editProperties.getValue("updateNotes") as Map<String, Any>
        assertEquals(2_048, updateNotes["maxItems"])
        val updateItem = updateNotes.getValue("items") as Map<String, Any>
        assertEquals(listOf("startBeat", "pitch"), updateItem["required"])
        assertEquals(22, (updateItem["anyOf"] as List<Map<String, Any>>).size)
        val updateProperties = updateItem.getValue("properties") as Map<String, Any>
        assertEquals(4_096.0, (updateProperties.getValue("durationBeats") as Map<String, Any>)["maximum"])
        assertEquals(1.0, (updateProperties.getValue("velocityNormalized") as Map<String, Any>)["maximum"])
        assertEquals("boolean", (updateProperties.getValue("repeatEnabled") as Map<String, Any>)["type"])
        assertEquals(
            mapOf(
                "recurrenceLength" to listOf("recurrenceMask"),
                "recurrenceMask" to listOf("recurrenceLength"),
            ),
            updateItem["dependentRequired"],
        )

        val transform = tools.first { it.name() == "bitwig_transform_launcher_clip" }
        assertEquals(
            listOf(
                "trackIndex", "expectedChannelId", "sceneIndex", "expectedSceneName", "expectedClipName",
                "expectedStepSizeBeats", "expectedObservedNoteCount", "expectedNotesTruncated", "confirmTransform",
            ),
            transform.inputSchema()["required"],
        )
        assertEquals(2, (transform.inputSchema()["anyOf"] as List<Map<String, Any>>).size)
        val transformProperties = transform.inputSchema()["properties"] as Map<String, Any>
        assertEquals(
            true,
            (transformProperties.getValue("confirmTransform") as Map<String, Any>)["const"],
        )
        assertEquals(
            4_096,
            (transformProperties.getValue("expectedObservedNoteCount") as Map<String, Any>)["maximum"],
        )

        val duplicateContent = tools.first { it.name() == "bitwig_duplicate_launcher_clip_content" }
        assertEquals(
            listOf(
                "trackIndex", "expectedChannelId", "sceneIndex", "expectedSceneName", "expectedClipName",
                "expectedPlayStartBeats", "expectedPlayStopBeats", "expectedLoopStartBeats",
                "expectedLoopLengthBeats", "expectedObservedNoteCount", "expectedNotesTruncated",
                "confirmDuplicateContent",
            ),
            duplicateContent.inputSchema()["required"],
        )
        val duplicateProperties = duplicateContent.inputSchema()["properties"] as Map<String, Any>
        assertEquals(
            true,
            (duplicateProperties.getValue("confirmDuplicateContent") as Map<String, Any>)["const"],
        )
        assertEquals(
            10_000_000.0,
            (duplicateProperties.getValue("expectedLoopLengthBeats") as Map<String, Any>)["maximum"],
        )

        val projectCue = tools.first { it.name() == "bitwig_set_project_cue" }
        assertEquals(2, (projectCue.inputSchema()["anyOf"] as List<Map<String, Any>>).size)
        val cueProperties = projectCue.inputSchema()["properties"] as Map<String, Any>
        assertEquals(1.0, (cueProperties.getValue("mixNormalized") as Map<String, Any>)["maximum"])

        val clearStates = tools.first { it.name() == "bitwig_clear_project_track_states" }
        assertEquals(3, (clearStates.inputSchema()["anyOf"] as List<Map<String, Any>>).size)
        val clearProperties = clearStates.inputSchema()["properties"] as Map<String, Any>
        assertEquals(true, (clearProperties.getValue("clearSolo") as Map<String, Any>)["const"])

        val groove = tools.first { it.name() == "bitwig_set_groove" }
        assertEquals(6, (groove.inputSchema()["anyOf"] as List<Map<String, Any>>).size)
        val grooveProperties = groove.inputSchema()["properties"] as Map<String, Any>
        assertEquals(
            1.0,
            (grooveProperties.getValue("accentPhaseNormalized") as Map<String, Any>)["maximum"],
        )

        val sceneCapture = tools.first { it.name() == "bitwig_create_scene_from_playing_clips" }
        assertEquals(listOf("expectedTotalSceneCount", "confirmCreate"), sceneCapture.inputSchema()["required"])
        val sceneCaptureProperties = sceneCapture.inputSchema()["properties"] as Map<String, Any>
        assertEquals(true, (sceneCaptureProperties.getValue("confirmCreate") as Map<String, Any>)["const"])

        listOf("bitwig_set_track_page", "bitwig_set_scene_page").forEach { toolName ->
            val pageTool = tools.first { it.name() == toolName }
            assertEquals(listOf("startIndex"), pageTool.inputSchema()["required"])
            val properties = pageTool.inputSchema()["properties"] as Map<String, Any>
            val startIndex = properties.getValue("startIndex") as Map<String, Any>
            assertEquals(0, startIndex["minimum"])
            assertEquals(1_000_000, startIndex["maximum"])
        }

        val mixer = tools.first { it.name() == "bitwig_set_track_mixer" }
        assertEquals(listOf("trackIndex"), mixer.inputSchema()["required"])
        val mixerProperties = mixer.inputSchema()["properties"] as Map<String, Any>
        assertEquals(63, (mixerProperties.getValue("trackIndex") as Map<String, Any>)["maximum"])
        assertEquals(1.0, (mixerProperties.getValue("volumeNormalized") as Map<String, Any>)["maximum"])
        assertEquals(0.0, (mixerProperties.getValue("panNormalized") as Map<String, Any>)["minimum"])
        assertEquals("boolean", (mixerProperties.getValue("armed") as Map<String, Any>)["type"])
        assertEquals(6, (mixer.inputSchema()["anyOf"] as List<Map<String, Any>>).size)

        val masterMixer = tools.first { it.name() == "bitwig_set_master_mixer" }
        assertEquals(listOf("expectedChannelId"), masterMixer.inputSchema()["required"])
        assertEquals(5, (masterMixer.inputSchema()["anyOf"] as List<Map<String, Any>>).size)
        val masterMixerProperties = masterMixer.inputSchema()["properties"] as Map<String, Any>
        assertEquals(
            1.0,
            (masterMixerProperties.getValue("volumeNormalized") as Map<String, Any>)["maximum"],
        )
        assertEquals("boolean", (masterMixerProperties.getValue("activated") as Map<String, Any>)["type"])

        listOf("bitwig_set_track_color", "bitwig_set_master_color").forEach { toolName ->
            val color = tools.first { it.name() == toolName }
            val required = color.inputSchema()["required"] as List<String>
            assertTrue(required.containsAll(listOf("expectedChannelId", "red", "green", "blue")))
            if (toolName == "bitwig_set_track_color") assertTrue("trackIndex" in required)
            val properties = color.inputSchema()["properties"] as Map<String, Any>
            listOf("red", "green", "blue").forEach { component ->
                val schema = properties.getValue(component) as Map<String, Any>
                assertEquals(0.0, schema["minimum"])
                assertEquals(1.0, schema["maximum"])
            }
        }

        val groupExpanded = tools.first { it.name() == "bitwig_set_track_group_expanded" }
        assertEquals(
            listOf("trackIndex", "expectedChannelId", "expanded"),
            groupExpanded.inputSchema()["required"],
        )
        val groupExpandedProperties = groupExpanded.inputSchema()["properties"] as Map<String, Any>
        assertEquals(
            63,
            (groupExpandedProperties.getValue("trackIndex") as Map<String, Any>)["maximum"],
        )
        assertEquals(
            "boolean",
            (groupExpandedProperties.getValue("expanded") as Map<String, Any>)["type"],
        )

        val trackUi = tools.first { it.name() == "bitwig_navigate_track_ui" }
        assertEquals(
            listOf("trackIndex", "expectedChannelId", "operation"),
            trackUi.inputSchema()["required"],
        )
        val trackUiProperties = trackUi.inputSchema()["properties"] as Map<String, Any>
        assertEquals(
            listOf("select_editor", "select_mixer", "show_arranger", "show_mixer"),
            (trackUiProperties.getValue("operation") as Map<String, Any>)["enum"],
        )

        val enterGroup = tools.first { it.name() == "bitwig_enter_track_group" }
        assertEquals(
            listOf("trackIndex", "expectedChannelId"),
            enterGroup.inputSchema()["required"],
        )
        assertEquals(false, enterGroup.inputSchema()["additionalProperties"])
        val parentGroup = tools.first { it.name() == "bitwig_navigate_to_parent_track_group" }
        assertEquals(
            listOf("expectedShownTopLevelChannelId"),
            parentGroup.inputSchema()["required"],
        )
        val parentProperties = parentGroup.inputSchema()["properties"] as Map<String, Any>
        assertEquals(
            1,
            (parentProperties.getValue("expectedShownTopLevelChannelId") as Map<String, Any>)["minLength"],
        )

        val masterInsert = tools.first { it.name() == "bitwig_insert_master_device" }
        assertEquals(
            listOf("expectedMasterChannelId", "location"),
            masterInsert.inputSchema()["required"],
        )
        val masterInsertProperties = masterInsert.inputSchema()["properties"] as Map<String, Any>
        assertEquals(
            listOf("bitwig", "vst2", "vst3", "clap"),
            (masterInsertProperties.getValue("provider") as Map<String, Any>)["enum"],
        )
        assertEquals(
            listOf("start", "end"),
            (masterInsertProperties.getValue("location") as Map<String, Any>)["enum"],
        )

        val masterReplace = tools.first { it.name() == "bitwig_replace_master_device" }
        assertEquals(
            listOf(
                "expectedMasterChannelId", "deviceIndex", "expectedDeviceName", "expectedPresetName",
                "confirmReplace",
            ),
            masterReplace.inputSchema()["required"],
        )
        val masterReplaceProperties = masterReplace.inputSchema()["properties"] as Map<String, Any>
        assertEquals(true, (masterReplaceProperties.getValue("confirmReplace") as Map<String, Any>)["const"])

        val masterFocus = tools.first { it.name() == "bitwig_focus_master_device_parameters" }
        assertEquals(
            listOf("expectedMasterChannelId", "deviceIndex", "expectedDeviceName", "expectedPresetName"),
            masterFocus.inputSchema()["required"],
        )
        val masterFocusProperties = masterFocus.inputSchema()["properties"] as Map<String, Any>
        assertEquals(255, (masterFocusProperties.getValue("pageIndex") as Map<String, Any>)["maximum"])

        val masterRemote = tools.first { it.name() == "bitwig_set_master_device_remote_control" }
        val masterRemoteProperties = masterRemote.inputSchema()["properties"] as Map<String, Any>
        assertEquals(7, (masterRemoteProperties.getValue("parameterIndex") as Map<String, Any>)["maximum"])
        assertEquals(1.0, (masterRemoteProperties.getValue("valueNormalized") as Map<String, Any>)["maximum"])

        val masterAutomation = tools.first {
            it.name() == "bitwig_manage_master_device_remote_control_automation"
        }
        val masterAutomationRequired = masterAutomation.inputSchema()["required"] as List<String>
        assertTrue(masterAutomationRequired.containsAll(listOf(
            "expectedMasterChannelId", "deviceIndex", "expectedDeviceName", "expectedPresetName",
            "pageIndex", "expectedPageName", "parameterIndex", "expectedParameterName",
            "expectedHasAutomation", "operation",
        )))
        val masterAutomationProperties = masterAutomation.inputSchema()["properties"] as Map<String, Any>
        assertEquals(
            listOf("write_gesture", "reset_value", "restore_automation_control", "delete_all_automation"),
            (masterAutomationProperties.getValue("operation") as Map<String, Any>)["enum"],
        )
        assertEquals(4, (masterAutomation.inputSchema()["oneOf"] as List<Map<String, Any>>).size)

        val masterDirect = tools.first { it.name() == "bitwig_set_master_device_direct_parameter" }
        assertEquals(
            listOf(
                "expectedMasterChannelId", "deviceIndex", "expectedDeviceName", "expectedPresetName",
                "valueNormalized",
            ),
            masterDirect.inputSchema()["required"],
        )
        val masterDirectProperties = masterDirect.inputSchema()["properties"] as Map<String, Any>
        assertEquals(1024, (masterDirectProperties.getValue("expectedParameterId") as Map<String, Any>)["maxLength"])

        val masterDirectPage = tools.first { it.name() == "bitwig_set_master_device_direct_parameter_page" }
        assertTrue((masterDirectPage.inputSchema()["properties"] as Map<String, Any>).containsKey("startIndex"))

        val masterEnabled = tools.first { it.name() == "bitwig_set_master_device_enabled" }
        assertTrue((masterEnabled.inputSchema()["required"] as List<String>).contains("enabled"))

        val masterUi = tools.first { it.name() == "bitwig_set_master_device_ui" }
        assertEquals(5, (masterUi.inputSchema()["anyOf"] as List<Map<String, Any>>).size)

        val masterMove = tools.first { it.name() == "bitwig_move_master_device" }
        val masterMoveProperties = masterMove.inputSchema()["properties"] as Map<String, Any>
        assertEquals(
            listOf("before", "after"),
            (masterMoveProperties.getValue("placement") as Map<String, Any>)["enum"],
        )
        assertTrue(masterMoveProperties.containsKey("expectedSourceMasterChannelId"))
        assertTrue(masterMoveProperties.containsKey("expectedDestinationMasterChannelId"))

        val masterDelete = tools.first { it.name() == "bitwig_delete_master_device" }
        val masterDeleteProperties = masterDelete.inputSchema()["properties"] as Map<String, Any>
        assertEquals(true, (masterDeleteProperties.getValue("confirmDelete") as Map<String, Any>)["const"])

        val performanceRouting = tools.first { it.name() == "bitwig_set_track_performance_routing" }
        assertEquals(listOf("trackIndex", "expectedChannelId"), performanceRouting.inputSchema()["required"])
        assertEquals(2, (performanceRouting.inputSchema()["anyOf"] as List<Map<String, Any>>).size)
        val performanceProperties = performanceRouting.inputSchema()["properties"] as Map<String, Any>
        assertEquals(63, (performanceProperties.getValue("trackIndex") as Map<String, Any>)["maximum"])
        assertEquals(
            listOf("A", "B", "AB"),
            (performanceProperties.getValue("crossFadeMode") as Map<String, Any>)["enum"],
        )

        val send = tools.first { it.name() == "bitwig_set_track_send" }
        assertEquals(
            listOf("trackIndex", "expectedChannelId", "sendIndex", "expectedSendName"),
            send.inputSchema()["required"],
        )
        val sendProperties = send.inputSchema()["properties"] as Map<String, Any>
        assertEquals(7, (sendProperties.getValue("sendIndex") as Map<String, Any>)["maximum"])
        assertEquals(
            listOf("auto", "pre", "post"),
            (sendProperties.getValue("mode") as Map<String, Any>)["enum"],
        )
        assertEquals(3, (send.inputSchema()["anyOf"] as List<Map<String, Any>>).size)

        val deviceInsert = tools.first { it.name() == "bitwig_insert_device" }
        assertEquals(
            listOf("trackIndex", "expectedChannelId", "location"),
            deviceInsert.inputSchema()["required"],
        )
        val deviceProperties = deviceInsert.inputSchema()["properties"] as Map<String, Any>
        assertEquals(
            listOf("bitwig", "vst2", "vst3", "clap"),
            (deviceProperties.getValue("provider") as Map<String, Any>)["enum"],
        )
        assertEquals(
            listOf("start", "end"),
            (deviceProperties.getValue("location") as Map<String, Any>)["enum"],
        )

        val replaceDevice = tools.first { it.name() == "bitwig_replace_device" }
        assertEquals(
            listOf(
                "trackIndex", "expectedChannelId", "deviceIndex", "expectedDeviceName", "expectedPresetName",
                "confirmReplace",
            ),
            replaceDevice.inputSchema()["required"],
        )
        val replaceDeviceProperties = replaceDevice.inputSchema()["properties"] as Map<String, Any>
        assertEquals(true, (replaceDeviceProperties.getValue("confirmReplace") as Map<String, Any>)["const"])

        val setDeviceEnabled = tools.first { it.name() == "bitwig_set_device_enabled" }
        assertEquals(
            listOf(
                "trackIndex", "expectedChannelId", "deviceIndex", "expectedDeviceName", "expectedPresetName",
                "enabled",
            ),
            setDeviceEnabled.inputSchema()["required"],
        )

        val moveDevice = tools.first { it.name() == "bitwig_move_device" }
        assertEquals(
            listOf(
                "sourceTrackIndex", "expectedSourceChannelId", "sourceDeviceIndex",
                "expectedSourceDeviceName", "expectedSourcePresetName", "destinationTrackIndex",
                "expectedDestinationChannelId", "destinationDeviceIndex", "expectedDestinationDeviceName",
                "expectedDestinationPresetName", "placement",
            ),
            moveDevice.inputSchema()["required"],
        )
        val moveDeviceProperties = moveDevice.inputSchema()["properties"] as Map<String, Any>
        assertEquals(
            listOf("before", "after"),
            (moveDeviceProperties.getValue("placement") as Map<String, Any>)["enum"],
        )

        val deleteDevice = tools.first { it.name() == "bitwig_delete_device" }
        val deleteDeviceProperties = deleteDevice.inputSchema()["properties"] as Map<String, Any>
        assertEquals(true, (deleteDeviceProperties.getValue("confirmDelete") as Map<String, Any>)["const"])

        val focusDevice = tools.first { it.name() == "bitwig_focus_device_parameters" }
        assertEquals(
            listOf("trackIndex", "expectedChannelId", "deviceIndex", "expectedDeviceName", "expectedPresetName"),
            focusDevice.inputSchema()["required"],
        )
        val focusProperties = focusDevice.inputSchema()["properties"] as Map<String, Any>
        assertEquals(15, (focusProperties.getValue("deviceIndex") as Map<String, Any>)["maximum"])
        assertEquals(255, (focusProperties.getValue("pageIndex") as Map<String, Any>)["maximum"])

        val nestedPage = tools.first { it.name() == "bitwig_set_device_nested_bank_page" }
        assertEquals(
            listOf(
                "deviceIndex", "expectedDeviceName", "expectedPresetName", "kind", "startIndex",
            ),
            nestedPage.inputSchema()["required"],
        )
        val nestedPageProperties = nestedPage.inputSchema()["properties"] as Map<String, Any>
        assertEquals(
            listOf("layers", "drum_pads"),
            (nestedPageProperties.getValue("kind") as Map<String, Any>)["enum"],
        )
        assertEquals(16383, (nestedPageProperties.getValue("startIndex") as Map<String, Any>)["maximum"])
        assertEquals(
            listOf("track", "master"),
            (nestedPageProperties.getValue("target") as Map<String, Any>)["enum"],
        )
        assertTrue(nestedPageProperties.containsKey("expectedMasterChannelId"))
        assertEquals(1, (nestedPage.inputSchema()["allOf"] as List<Map<String, Any>>).size)

        val nestedDevicePage = tools.first { it.name() == "bitwig_set_device_nested_device_page" }
        assertEquals(
            listOf(
                "deviceIndex", "expectedDeviceName", "expectedPresetName", "kind",
                "nestedChannelBankIndex", "expectedNestedChannelId", "expectedNestedChannelName", "startIndex",
            ),
            nestedDevicePage.inputSchema()["required"],
        )
        val nestedDeviceProperties = nestedDevicePage.inputSchema()["properties"] as Map<String, Any>
        assertEquals(15, (nestedDeviceProperties.getValue("nestedChannelBankIndex") as Map<String, Any>)["maximum"])

        val nestedFocus = tools.first { it.name() == "bitwig_focus_nested_device_parameters" }
        assertEquals(
            listOf(
                "deviceIndex", "expectedDeviceName", "expectedPresetName", "kind",
                "nestedChannelBankIndex", "expectedNestedChannelId", "expectedNestedChannelName",
                "nestedDeviceBankIndex", "expectedNestedDeviceName", "expectedNestedPresetName",
            ),
            nestedFocus.inputSchema()["required"],
        )
        val nestedFocusProperties = nestedFocus.inputSchema()["properties"] as Map<String, Any>
        assertEquals(255, (nestedFocusProperties.getValue("pageIndex") as Map<String, Any>)["maximum"])
        assertEquals(
            listOf("track", "master"),
            (nestedFocusProperties.getValue("target") as Map<String, Any>)["enum"],
        )
        assertTrue(nestedFocusProperties.containsKey("expectedMasterChannelId"))

        val nestedRemote = tools.first { it.name() == "bitwig_set_nested_device_remote_control" }
        val nestedRemoteProperties = nestedRemote.inputSchema()["properties"] as Map<String, Any>
        assertEquals(7, (nestedRemoteProperties.getValue("parameterIndex") as Map<String, Any>)["maximum"])
        assertEquals(1.0, (nestedRemoteProperties.getValue("valueNormalized") as Map<String, Any>)["maximum"])

        val nestedAutomation = tools.first {
            it.name() == "bitwig_manage_nested_device_remote_control_automation"
        }
        val nestedAutomationRequired = nestedAutomation.inputSchema()["required"] as List<String>
        assertTrue(nestedAutomationRequired.containsAll(listOf(
            "deviceIndex", "expectedDeviceName", "expectedPresetName", "kind",
            "nestedChannelBankIndex", "expectedNestedChannelId", "expectedNestedChannelName",
            "nestedDeviceBankIndex", "expectedNestedDeviceName", "expectedNestedPresetName",
            "pageIndex", "expectedPageName", "parameterIndex", "expectedParameterName",
            "expectedHasAutomation", "operation",
        )))
        assertEquals(1, (nestedAutomation.inputSchema()["allOf"] as List<Map<String, Any>>).size)
        assertEquals(4, (nestedAutomation.inputSchema()["oneOf"] as List<Map<String, Any>>).size)

        val nestedDirect = tools.first { it.name() == "bitwig_set_nested_device_direct_parameter" }
        val nestedDirectProperties = nestedDirect.inputSchema()["properties"] as Map<String, Any>
        assertEquals(1_000_000, (nestedDirectProperties.getValue("parameterIndex") as Map<String, Any>)["maximum"])
        assertEquals(1024, (nestedDirectProperties.getValue("expectedParameterId") as Map<String, Any>)["maxLength"])
        assertEquals(2, (nestedDirect.inputSchema()["oneOf"] as List<Map<String, Any>>).size)

        val nestedDirectPage = tools.first {
            it.name() == "bitwig_set_nested_device_direct_parameter_page"
        }
        val nestedDirectPageProperties = nestedDirectPage.inputSchema()["properties"] as Map<String, Any>
        assertEquals(
            1_000_000,
            (nestedDirectPageProperties.getValue("startIndex") as Map<String, Any>)["maximum"],
        )

        val nestedPresetFilter = tools.first { it.name() == "bitwig_set_nested_device_preset_filter" }
        assertEquals(2, (nestedPresetFilter.inputSchema()["anyOf"] as List<Map<String, Any>>).size)
        val nestedPresetFilterProperties = nestedPresetFilter.inputSchema()["properties"] as Map<String, Any>
        assertEquals(511, (nestedPresetFilterProperties.getValue("categoryIndex") as Map<String, Any>)["maximum"])
        val nestedPresetLoad = tools.first { it.name() == "bitwig_load_nested_device_preset" }
        val nestedPresetLoadProperties = nestedPresetLoad.inputSchema()["properties"] as Map<String, Any>
        assertEquals(511, (nestedPresetLoadProperties.getValue("presetIndex") as Map<String, Any>)["maximum"])
        assertTrue((nestedPresetLoad.inputSchema()["required"] as List<String>).contains("expectedTargetPresetName"))

        val activeChain = tools.first { it.name() == "bitwig_set_device_active_chain" }
        val activeChainProperties = activeChain.inputSchema()["properties"] as Map<String, Any>
        assertEquals(
            16_384,
            (activeChainProperties.getValue("expectedChainCount") as Map<String, Any>)["maximum"],
        )
        assertEquals(
            16_383,
            (activeChainProperties.getValue("activeChainIndex") as Map<String, Any>)["maximum"],
        )
        assertEquals(1, (activeChain.inputSchema()["allOf"] as List<Map<String, Any>>).size)
        val nestedActiveChain = tools.first { it.name() == "bitwig_set_nested_device_active_chain" }
        assertTrue(
            (nestedActiveChain.inputSchema()["required"] as List<String>).contains("expectedActiveChainIndex"),
        )
        val nestedUi = tools.first { it.name() == "bitwig_set_nested_device_ui" }
        assertEquals(5, (nestedUi.inputSchema()["anyOf"] as List<Map<String, Any>>).size)
        val nestedUiProperties = nestedUi.inputSchema()["properties"] as Map<String, Any>
        assertEquals("boolean", (nestedUiProperties.getValue("windowOpen") as Map<String, Any>)["type"])

        val nestedMixer = tools.first { it.name() == "bitwig_set_device_nested_channel_mixer" }
        assertEquals(
            listOf(
                "deviceIndex", "expectedDeviceName", "expectedPresetName", "kind",
                "nestedChannelBankIndex", "expectedNestedChannelId", "expectedNestedChannelName",
            ),
            nestedMixer.inputSchema()["required"],
        )
        assertEquals(5, (nestedMixer.inputSchema()["anyOf"] as List<Map<String, Any>>).size)
        val nestedMixerProperties = nestedMixer.inputSchema()["properties"] as Map<String, Any>
        assertEquals(1.0, (nestedMixerProperties.getValue("volumeNormalized") as Map<String, Any>)["maximum"])

        val nestedInsert = tools.first { it.name() == "bitwig_insert_nested_device" }
        assertEquals(
            listOf(
                "deviceIndex", "expectedDeviceName", "expectedPresetName", "kind",
                "nestedChannelBankIndex", "expectedNestedChannelId", "expectedNestedChannelName", "location",
            ),
            nestedInsert.inputSchema()["required"],
        )
        val nestedInsertProperties = nestedInsert.inputSchema()["properties"] as Map<String, Any>
        assertEquals(
            listOf("bitwig", "vst2", "vst3", "clap"),
            (nestedInsertProperties.getValue("provider") as Map<String, Any>)["enum"],
        )
        val nestedReplace = tools.first { it.name() == "bitwig_replace_nested_device" }
        assertTrue((nestedReplace.inputSchema()["required"] as List<String>).contains("confirmReplace"))

        val nestedEnabled = tools.first { it.name() == "bitwig_set_nested_device_enabled" }
        val nestedEnabledProperties = nestedEnabled.inputSchema()["properties"] as Map<String, Any>
        assertEquals(7, (nestedEnabledProperties.getValue("nestedDeviceBankIndex") as Map<String, Any>)["maximum"])
        assertTrue((nestedEnabled.inputSchema()["required"] as List<String>).contains("enabled"))

        val nestedMove = tools.first { it.name() == "bitwig_move_nested_device" }
        val nestedMoveProperties = nestedMove.inputSchema()["properties"] as Map<String, Any>
        assertEquals(
            listOf("before", "after"),
            (nestedMoveProperties.getValue("placement") as Map<String, Any>)["enum"],
        )
        val nestedCopyToChain = tools.first { it.name() == "bitwig_copy_nested_device_to_chain" }
        val nestedCopyProperties = nestedCopyToChain.inputSchema()["properties"] as Map<String, Any>
        assertEquals(
            listOf("layers", "drum_pads"),
            (nestedCopyProperties.getValue("destinationKind") as Map<String, Any>)["enum"],
        )
        assertEquals(
            15,
            (nestedCopyProperties.getValue("destinationNestedChannelBankIndex") as Map<String, Any>)["maximum"],
        )
        assertEquals(
            listOf("start", "end"),
            (nestedCopyProperties.getValue("location") as Map<String, Any>)["enum"],
        )
        val nestedMoveToChain = tools.first { it.name() == "bitwig_move_nested_device_to_chain" }
        val nestedMoveToChainProperties = nestedMoveToChain.inputSchema()["properties"] as Map<String, Any>
        assertEquals(true, (nestedMoveToChainProperties.getValue("confirmMove") as Map<String, Any>)["const"])
        assertTrue((nestedMoveToChain.inputSchema()["required"] as List<String>).contains("confirmMove"))
        val topLevelCopy = tools.first { it.name() == "bitwig_copy_device_to_chain" }
        val topLevelCopyProperties = topLevelCopy.inputSchema()["properties"] as Map<String, Any>
        assertEquals(
            listOf("track", "master"),
            (topLevelCopyProperties.getValue("sourceTarget") as Map<String, Any>)["enum"],
        )
        assertEquals(
            listOf("start", "end"),
            (topLevelCopyProperties.getValue("location") as Map<String, Any>)["enum"],
        )
        assertEquals(2, (topLevelCopy.inputSchema()["allOf"] as List<Map<String, Any>>).size)
        val topLevelMove = tools.first { it.name() == "bitwig_move_device_to_chain" }
        val topLevelMoveProperties = topLevelMove.inputSchema()["properties"] as Map<String, Any>
        assertEquals(true, (topLevelMoveProperties.getValue("confirmMove") as Map<String, Any>)["const"])
        assertTrue((topLevelMove.inputSchema()["required"] as List<String>).contains("confirmMove"))
        val planDeviceBatch = tools.first { it.name() == "bitwig_plan_device_batch_move" }
        val planDeviceBatchProperties = planDeviceBatch.inputSchema()["properties"] as Map<String, Any>
        assertEquals(
            listOf("start", "end", "before", "after"),
            (planDeviceBatchProperties.getValue("placement") as Map<String, Any>)["enum"],
        )
        assertEquals(16, (planDeviceBatchProperties.getValue("sources") as Map<String, Any>)["maxItems"])
        assertEquals(3, (planDeviceBatch.inputSchema()["allOf"] as List<Map<String, Any>>).size)
        assertFalse(planDeviceBatchProperties.containsKey("confirmMove"))
        val moveDeviceBatch = tools.first { it.name() == "bitwig_move_devices_batch" }
        val moveDeviceBatchProperties = moveDeviceBatch.inputSchema()["properties"] as Map<String, Any>
        assertEquals(
            true,
            (moveDeviceBatchProperties.getValue("confirmMove") as Map<String, Any>)["const"],
        )
        assertTrue((moveDeviceBatch.inputSchema()["required"] as List<String>).contains("confirmMove"))
        val identitySchema = moveDeviceBatchProperties.getValue("destinationDevice") as Map<String, Any>
        assertEquals(
            listOf("deviceIndex", "expectedDeviceName", "expectedPresetName", "expectedDeviceType"),
            identitySchema["required"],
        )
        val nestedDelete = tools.first { it.name() == "bitwig_delete_nested_device" }
        val nestedDeleteProperties = nestedDelete.inputSchema()["properties"] as Map<String, Any>
        assertEquals(true, (nestedDeleteProperties.getValue("confirmDelete") as Map<String, Any>)["const"])

        val openBrowser = tools.first { it.name() == "bitwig_open_popup_browser" }
        assertEquals(
            listOf("operation"),
            openBrowser.inputSchema()["required"],
        )
        assertEquals(2, (openBrowser.inputSchema()["allOf"] as List<Map<String, Any>>).size)
        val browserContextProperties = openBrowser.inputSchema()["properties"] as Map<String, Any>
        assertEquals(
            listOf("track", "master"),
            (browserContextProperties.getValue("target") as Map<String, Any>)["enum"],
        )
        assertTrue(browserContextProperties.containsKey("expectedMasterChannelId"))
        assertEquals(
            listOf("insert_start", "insert_end", "replace", "insert_clip"),
            (browserContextProperties.getValue("operation") as Map<String, Any>)["enum"],
        )
        assertEquals(127, (browserContextProperties.getValue("sceneIndex") as Map<String, Any>)["maximum"])
        assertEquals(
            false,
            (browserContextProperties.getValue("expectedHasContent") as Map<String, Any>)["const"],
        )
        val browserOperationCondition =
            (openBrowser.inputSchema()["allOf"] as List<Map<String, Any>>)[1]
        val browserOperationBranches = browserOperationCondition.getValue("oneOf") as List<Map<String, Any>>
        assertEquals(3, browserOperationBranches.size)
        assertEquals(
            listOf("sceneIndex", "expectedSceneName", "expectedHasContent"),
            browserOperationBranches[2]["required"],
        )
        val clipBrowserProperties = browserOperationBranches[2].getValue("properties") as Map<String, Any>
        assertEquals("insert_clip", (clipBrowserProperties.getValue("operation") as Map<String, Any>)["const"])
        assertEquals("track", (clipBrowserProperties.getValue("target") as Map<String, Any>)["const"])

        val browserFilter = tools.first { it.name() == "bitwig_set_popup_browser_filter" }
        val browserFilterProperties = browserFilter.inputSchema()["properties"] as Map<String, Any>
        assertEquals(-1, (browserFilterProperties.getValue("itemBankIndex") as Map<String, Any>)["minimum"])
        assertEquals(31, (browserFilterProperties.getValue("itemBankIndex") as Map<String, Any>)["maximum"])

        val browserPage = tools.first { it.name() == "bitwig_set_popup_browser_page" }
        val browserPageProperties = browserPage.inputSchema()["properties"] as Map<String, Any>
        assertTrue(
            ((browserPageProperties.getValue("column") as Map<String, Any>)["enum"] as List<String>)
                .contains("results"),
        )

        val browserCommit = tools.first { it.name() == "bitwig_commit_popup_browser" }
        assertEquals(
            listOf(
                "operation", "resultBankIndex", "expectedResultName", "confirmCommit",
            ),
            browserCommit.inputSchema()["required"],
        )
        val browserCommitProperties = browserCommit.inputSchema()["properties"] as Map<String, Any>
        assertEquals(true, (browserCommitProperties.getValue("confirmCommit") as Map<String, Any>)["const"])

        val setRemoteControl = tools.first { it.name() == "bitwig_set_device_remote_control" }
        assertEquals(
            listOf(
                "trackIndex", "expectedChannelId", "deviceIndex", "expectedDeviceName", "expectedPresetName", "pageIndex",
                "expectedPageName", "parameterIndex", "expectedParameterName", "valueNormalized",
            ),
            setRemoteControl.inputSchema()["required"],
        )
        val parameterProperties = setRemoteControl.inputSchema()["properties"] as Map<String, Any>
        assertEquals(7, (parameterProperties.getValue("parameterIndex") as Map<String, Any>)["maximum"])
        assertEquals(1.0, (parameterProperties.getValue("valueNormalized") as Map<String, Any>)["maximum"])

        val trackAutomation = tools.first {
            it.name() == "bitwig_manage_device_remote_control_automation"
        }
        assertEquals(
            listOf(
                "trackIndex", "expectedChannelId", "deviceIndex", "expectedDeviceName", "expectedPresetName",
                "pageIndex", "expectedPageName", "parameterIndex", "expectedParameterName",
                "expectedHasAutomation", "operation",
            ),
            trackAutomation.inputSchema()["required"],
        )
        val trackAutomationProperties = trackAutomation.inputSchema()["properties"] as Map<String, Any>
        assertEquals(0.0, (trackAutomationProperties.getValue("valueNormalized") as Map<String, Any>)["minimum"])
        assertEquals(1.0, (trackAutomationProperties.getValue("valueNormalized") as Map<String, Any>)["maximum"])
        val operationBranches = trackAutomation.inputSchema()["oneOf"] as List<Map<String, Any>>
        assertEquals(4, operationBranches.size)
        assertEquals(
            listOf("valueNormalized", "confirmAutomationWrite"),
            operationBranches[0]["required"],
        )
        val automationDeleteProperties = operationBranches[3].getValue("properties") as Map<String, Any>
        assertEquals(
            true,
            (automationDeleteProperties.getValue("expectedHasAutomation") as Map<String, Any>)["const"],
        )
        assertEquals(listOf("confirmDeleteAutomation"), operationBranches[3]["required"])

        val setDirectParameter = tools.first { it.name() == "bitwig_set_device_direct_parameter" }
        assertEquals(
            listOf(
                "trackIndex", "expectedChannelId", "deviceIndex", "expectedDeviceName", "expectedPresetName",
                "valueNormalized",
            ),
            setDirectParameter.inputSchema()["required"],
        )
        val directProperties = setDirectParameter.inputSchema()["properties"] as Map<String, Any>
        assertEquals(1_000_000, (directProperties.getValue("parameterIndex") as Map<String, Any>)["maximum"])
        assertEquals(1024, (directProperties.getValue("expectedParameterId") as Map<String, Any>)["maxLength"])
        assertEquals(0.0, (directProperties.getValue("valueNormalized") as Map<String, Any>)["minimum"])

        val directPage = tools.first { it.name() == "bitwig_set_device_direct_parameter_page" }
        val directPageProperties = directPage.inputSchema()["properties"] as Map<String, Any>
        assertEquals(1_000_000, (directPageProperties.getValue("startIndex") as Map<String, Any>)["maximum"])

        val mixerBatch = tools.first { it.name() == "bitwig_set_tracks_mixer" }
        assertEquals(listOf("updates"), mixerBatch.inputSchema()["required"])
        val batchProperties = mixerBatch.inputSchema()["properties"] as Map<String, Any>
        val updates = batchProperties.getValue("updates") as Map<String, Any>
        assertEquals(64, updates["maxItems"])
        val batchItem = updates.getValue("items") as Map<String, Any>
        assertEquals(listOf("trackIndex", "expectedChannelId"), batchItem["required"])

        val actions = tools.first { it.name() == "bitwig_get_actions" }
        val actionPageProperties = actions.inputSchema()["properties"] as Map<String, Any>
        assertEquals(0, (actionPageProperties.getValue("startIndex") as Map<String, Any>)["minimum"])
        val invokeActionSchema = tools.first { it.name() == "bitwig_invoke_action" }.inputSchema()
        assertEquals(
            listOf(
                "actionId", "expectedName", "expectedCategoryId", "expectedCategoryName",
                "expectedMenuItemText", "confirmInvoke", "confirmUiContextDependent",
            ),
            invokeActionSchema["required"],
        )

        val recordingQuantization = tools.first { it.name() == "bitwig_set_recording_quantization" }
        assertEquals(2, (recordingQuantization.inputSchema()["anyOf"] as List<Map<String, Any>>).size)
        val audioEngine = tools.first { it.name() == "bitwig_set_audio_engine" }
        assertEquals(listOf("active"), audioEngine.inputSchema()["required"])
        val deviceUi = tools.first { it.name() == "bitwig_set_device_ui" }
        assertEquals(5, (deviceUi.inputSchema()["anyOf"] as List<Map<String, Any>>).size)

        val presetFilter = tools.first { it.name() == "bitwig_set_device_preset_filter" }
        assertEquals(
            listOf("deviceIndex", "expectedDeviceName", "expectedPresetName"),
            presetFilter.inputSchema()["required"],
        )
        assertEquals(1, (presetFilter.inputSchema()["allOf"] as List<Map<String, Any>>).size)
        assertEquals(2, (presetFilter.inputSchema()["anyOf"] as List<Map<String, Any>>).size)
        val presetFilterProperties = presetFilter.inputSchema()["properties"] as Map<String, Any>
        assertEquals(511, (presetFilterProperties.getValue("categoryIndex") as Map<String, Any>)["maximum"])

        val loadPreset = tools.first { it.name() == "bitwig_load_device_preset" }
        assertEquals(
            listOf(
                "deviceIndex", "expectedDeviceName", "expectedCurrentPresetName", "presetIndex",
                "expectedTargetPresetName",
            ),
            loadPreset.inputSchema()["required"],
        )
        val loadPresetProperties = loadPreset.inputSchema()["properties"] as Map<String, Any>
        assertTrue(loadPresetProperties.containsKey("expectedMasterChannelId"))
        assertEquals(1, (loadPreset.inputSchema()["allOf"] as List<Map<String, Any>>).size)

        val transportSettings = tools.first { it.name() == "bitwig_set_transport" }
        val transportProperties = transportSettings.inputSchema()["properties"] as Map<String, Any>
        assertEquals(
            listOf("none", "one_bar", "two_bars", "four_bars"),
            (transportProperties.getValue("preRoll") as Map<String, Any>)["enum"],
        )
        assertEquals(
            listOf(1, 2, 4, 8, 16, 32, 64),
            (transportProperties.getValue("timeSignatureDenominator") as Map<String, Any>)["enum"],
        )
        assertEquals(22, (transportSettings.inputSchema()["anyOf"] as List<Map<String, Any>>).size)
        assertEquals(
            1.0,
            (transportProperties.getValue("crossfadeNormalized") as Map<String, Any>)["maximum"],
        )
        assertEquals(
            10_000_000.0,
            (transportProperties.getValue("punchInPositionBeats") as Map<String, Any>)["maximum"],
        )
        assertEquals(
            0.0,
            (transportProperties.getValue("punchOutPositionBeats") as Map<String, Any>)["minimum"],
        )
        val transportDependentRequired =
            transportSettings.inputSchema()["dependentRequired"] as Map<String, List<String>>
        assertEquals(listOf("punchOutPositionBeats"), transportDependentRequired["punchInPositionBeats"])
        assertEquals(listOf("punchInPositionBeats"), transportDependentRequired["punchOutPositionBeats"])
        assertEquals(
            listOf(
                "off", "play_recorded", "record_next_free_slot", "stop", "return_to_arrangement",
                "return_to_previous_clip", "play_random",
            ),
            (transportProperties.getValue("clipLauncherPostRecordingAction") as Map<String, Any>)["enum"],
        )

        val record = tools.first { it.name() == "bitwig_transport_record" }
        assertEquals(listOf("confirmRecord"), record.inputSchema()["required"])
        val recordProperties = record.inputSchema()["properties"] as Map<String, Any>
        assertEquals(true, (recordProperties.getValue("confirmRecord") as Map<String, Any>)["const"])

        listOf(
            "bitwig_transport_continue", "bitwig_transport_restart",
            "bitwig_transport_jump_to_play_start",
        ).forEach { name ->
            val navigation = tools.first { it.name() == name }
            assertEquals(
                listOf(
                    "expectedPlaying", "expectedRecording", "expectedPositionBeats",
                    "expectedPlayStartPositionBeats", "confirmNavigation",
                ),
                navigation.inputSchema()["required"],
            )
            val properties = navigation.inputSchema()["properties"] as Map<String, Any>
            assertEquals(false, (properties.getValue("expectedRecording") as Map<String, Any>)["const"])
            assertEquals(true, (properties.getValue("confirmNavigation") as Map<String, Any>)["const"])
            assertEquals(
                10_000_000.0,
                (properties.getValue("expectedPositionBeats") as Map<String, Any>)["maximum"],
            )
            assertEquals(false, navigation.inputSchema()["additionalProperties"])
        }

        val startMasterRecording = tools.first { it.name() == "bitwig_start_master_recording" }
        assertEquals(
            listOf("expectedProjectName", "expectedActive", "confirmStart"),
            startMasterRecording.inputSchema()["required"],
        )
        val startMasterRecordingProperties =
            startMasterRecording.inputSchema()["properties"] as Map<String, Any>
        assertEquals(false, (startMasterRecordingProperties.getValue("expectedActive") as Map<String, Any>)["const"])
        assertEquals(true, (startMasterRecordingProperties.getValue("confirmStart") as Map<String, Any>)["const"])

        val stopMasterRecording = tools.first { it.name() == "bitwig_stop_master_recording" }
        assertEquals(
            listOf(
                "expectedProjectName", "expectedActive", "expectedMinimumDurationMilliseconds", "confirmStop",
            ),
            stopMasterRecording.inputSchema()["required"],
        )
        val stopMasterRecordingProperties =
            stopMasterRecording.inputSchema()["properties"] as Map<String, Any>
        assertEquals(true, (stopMasterRecordingProperties.getValue("expectedActive") as Map<String, Any>)["const"])
        assertEquals(
            Int.MAX_VALUE,
            (stopMasterRecordingProperties.getValue("expectedMinimumDurationMilliseconds") as Map<String, Any>)["maximum"],
        )
        assertEquals(true, (stopMasterRecordingProperties.getValue("confirmStop") as Map<String, Any>)["const"])

        val automationWrite = tools.first { it.name() == "bitwig_set_automation_write" }
        assertEquals(4, (automationWrite.inputSchema()["anyOf"] as List<Map<String, Any>>).size)
        assertEquals(2, (automationWrite.inputSchema()["allOf"] as List<Map<String, Any>>).size)
        val automationProperties = automationWrite.inputSchema()["properties"] as Map<String, Any>
        assertEquals(
            listOf("latch", "touch", "write"),
            (automationProperties.getValue("mode") as Map<String, Any>)["enum"],
        )
        assertEquals(
            true,
            (automationProperties.getValue("confirmAutomationWrite") as Map<String, Any>)["const"],
        )

        val createTrack = tools.first { it.name() == "bitwig_create_track" }
        assertEquals(listOf("type"), createTrack.inputSchema()["required"])
        val createTrackProperties = createTrack.inputSchema()["properties"] as Map<String, Any>
        assertEquals(
            listOf("audio", "instrument", "effect"),
            (createTrackProperties.getValue("type") as Map<String, Any>)["enum"],
        )
        assertEquals(-1, (createTrackProperties.getValue("position") as Map<String, Any>)["minimum"])

        val renameTrack = tools.first { it.name() == "bitwig_rename_track" }
        assertEquals(
            listOf("trackIndex", "expectedChannelId", "name"),
            renameTrack.inputSchema()["required"],
        )

        val moveTrack = tools.first { it.name() == "bitwig_move_track" }
        assertEquals(
            listOf(
                "sourceTrackIndex", "expectedSourceChannelId", "destinationTrackIndex",
                "expectedDestinationChannelId", "placement",
            ),
            moveTrack.inputSchema()["required"],
        )

        val planTrackBatchMove = tools.first { it.name() == "bitwig_plan_track_batch_move" }
        assertEquals(
            listOf(
                "expectedProjectName", "expectedTotalTrackCount", "expectedTrackOrder",
                "sources", "destination", "placement",
            ),
            planTrackBatchMove.inputSchema()["required"],
        )
        val planBatchProperties = planTrackBatchMove.inputSchema()["properties"] as Map<String, Any>
        assertEquals(
            true,
            (planBatchProperties.getValue("expectedTrackOrder") as Map<String, Any>)["uniqueItems"],
        )
        assertEquals(63, (planBatchProperties.getValue("sources") as Map<String, Any>)["maxItems"])
        assertFalse(planBatchProperties.containsKey("confirmMove"))

        val moveTracksBatch = tools.first { it.name() == "bitwig_move_tracks_batch" }
        assertEquals(
            listOf(
                "expectedProjectName", "expectedTotalTrackCount", "expectedTrackOrder",
                "sources", "destination", "placement", "confirmMove",
            ),
            moveTracksBatch.inputSchema()["required"],
        )
        val moveBatchProperties = moveTracksBatch.inputSchema()["properties"] as Map<String, Any>
        assertEquals(true, (moveBatchProperties.getValue("confirmMove") as Map<String, Any>)["const"])
        val destinationSchema = moveBatchProperties.getValue("destination") as Map<String, Any>
        assertEquals(
            listOf("trackIndex", "expectedChannelId", "expectedTrackName", "expectedParentChannelId"),
            destinationSchema["required"],
        )

        val planTrackBatchCopy = tools.first { it.name() == "bitwig_plan_track_batch_copy" }
        assertEquals(
            listOf(
                "expectedProjectName", "expectedTotalTrackCount", "expectedTrackOrder",
                "sources", "destination", "placement",
            ),
            planTrackBatchCopy.inputSchema()["required"],
        )
        val planCopyProperties = planTrackBatchCopy.inputSchema()["properties"] as Map<String, Any>
        assertEquals(63, (planCopyProperties.getValue("sources") as Map<String, Any>)["maxItems"])
        assertFalse(planCopyProperties.containsKey("confirmCopy"))
        val copyTracksBatchSchema = tools.first { it.name() == "bitwig_copy_tracks_batch" }.inputSchema()
        assertEquals(
            listOf(
                "expectedProjectName", "expectedTotalTrackCount", "expectedTrackOrder",
                "sources", "destination", "placement", "confirmCopy",
            ),
            copyTracksBatchSchema["required"],
        )
        val copyBatchProperties = copyTracksBatchSchema["properties"] as Map<String, Any>
        assertEquals(true, (copyBatchProperties.getValue("confirmCopy") as Map<String, Any>)["const"])
        assertEquals(false, copyTracksBatchSchema["additionalProperties"])

        val planGrouping = tools.first { it.name() == "bitwig_plan_track_grouping" }
        assertEquals(
            listOf(
                "expectedProjectName", "expectedTotalTrackCount", "expectedTrackOrder",
                "sources", "targetGroup", "groupPlacement",
            ),
            planGrouping.inputSchema()["required"],
        )
        assertEquals(false, planGrouping.inputSchema()["additionalProperties"])
        val planGroupingProperties = planGrouping.inputSchema()["properties"] as Map<String, Any>
        assertEquals(
            listOf("start", "end", "before", "after"),
            (planGroupingProperties.getValue("groupPlacement") as Map<String, Any>)["enum"],
        )
        assertTrue(planGroupingProperties.containsKey("targetChild"))
        val groupingConditions = planGrouping.inputSchema()["allOf"] as List<Map<String, Any>>
        assertEquals(2, groupingConditions.size)
        assertEquals(
            mapOf("required" to listOf("targetChild")),
            groupingConditions[0]["then"],
        )
        assertFalse(planGroupingProperties.containsKey("confirmMove"))
        val targetGroupSchema = planGroupingProperties.getValue("targetGroup") as Map<String, Any>
        assertEquals(
            listOf("trackIndex", "expectedChannelId", "expectedTrackName", "expectedParentChannelId"),
            targetGroupSchema["required"],
        )

        val moveIntoGroup = tools.first { it.name() == "bitwig_move_tracks_into_group" }
        assertEquals(
            listOf(
                "expectedProjectName", "expectedTotalTrackCount", "expectedTrackOrder",
                "sources", "targetGroup", "groupPlacement", "confirmMove",
            ),
            moveIntoGroup.inputSchema()["required"],
        )
        val moveIntoGroupProperties = moveIntoGroup.inputSchema()["properties"] as Map<String, Any>
        assertEquals(true, (moveIntoGroupProperties.getValue("confirmMove") as Map<String, Any>)["const"])

        val planTopLevel = tools.first { it.name() == "bitwig_plan_track_top_level_move" }
        assertEquals(
            listOf(
                "expectedProjectName", "expectedTotalTrackCount", "expectedTrackOrder",
                "sources", "topLevelPlacement",
            ),
            planTopLevel.inputSchema()["required"],
        )
        assertEquals(false, planTopLevel.inputSchema()["additionalProperties"])
        val topLevelProperties = planTopLevel.inputSchema()["properties"] as Map<String, Any>
        assertEquals(
            listOf("start", "end", "before", "after"),
            (topLevelProperties.getValue("topLevelPlacement") as Map<String, Any>)["enum"],
        )
        assertTrue(topLevelProperties.containsKey("targetTrack"))
        val topLevelConditions = planTopLevel.inputSchema()["allOf"] as List<Map<String, Any>>
        assertEquals(mapOf("required" to listOf("targetTrack")), topLevelConditions[0]["then"])
        assertFalse(topLevelProperties.containsKey("confirmMove"))

        val moveTopLevel = tools.first { it.name() == "bitwig_move_tracks_to_top_level" }
        assertEquals(
            listOf(
                "expectedProjectName", "expectedTotalTrackCount", "expectedTrackOrder",
                "sources", "topLevelPlacement", "confirmMove",
            ),
            moveTopLevel.inputSchema()["required"],
        )
        val moveTopLevelProperties = moveTopLevel.inputSchema()["properties"] as Map<String, Any>
        assertEquals(true, (moveTopLevelProperties.getValue("confirmMove") as Map<String, Any>)["const"])

        val deleteTrack = tools.first { it.name() == "bitwig_delete_track" }
        assertEquals(
            listOf("trackIndex", "expectedChannelId", "expectedTrackName", "confirmDelete"),
            deleteTrack.inputSchema()["required"],
        )
        val deleteProperties = deleteTrack.inputSchema()["properties"] as Map<String, Any>
        assertEquals(true, (deleteProperties.getValue("confirmDelete") as Map<String, Any>)["const"])

        val createScenes = tools.first { it.name() == "bitwig_create_scenes" }
        val createSceneProperties = createScenes.inputSchema()["properties"] as Map<String, Any>
        assertEquals(64, (createSceneProperties.getValue("count") as Map<String, Any>)["maximum"])

        val renameScene = tools.first { it.name() == "bitwig_rename_scene" }
        assertEquals(
            listOf("sceneIndex", "expectedName", "name"),
            renameScene.inputSchema()["required"],
        )

        val sceneColor = tools.first { it.name() == "bitwig_set_scene_color" }
        assertEquals(
            listOf("sceneIndex", "expectedName", "red", "green", "blue"),
            sceneColor.inputSchema()["required"],
        )
        val sceneColorProperties = sceneColor.inputSchema()["properties"] as Map<String, Any>
        assertEquals(0.0, (sceneColorProperties.getValue("red") as Map<String, Any>)["minimum"])
        assertEquals(1.0, (sceneColorProperties.getValue("blue") as Map<String, Any>)["maximum"])

        val moveScene = tools.first { it.name() == "bitwig_move_scene" }
        assertEquals(
            listOf(
                "sourceSceneIndex", "expectedSourceName", "destinationSceneIndex",
                "expectedDestinationName", "placement",
            ),
            moveScene.inputSchema()["required"],
        )

        val planSceneBatchCopy = tools.first { it.name() == "bitwig_plan_scene_batch_copy" }
        assertEquals(
            listOf(
                "expectedProjectName", "expectedTotalSceneCount", "expectedSceneOrder",
                "sourceSceneIndices", "destinationSceneIndex", "placement",
            ),
            planSceneBatchCopy.inputSchema()["required"],
        )
        val planSceneBatchProperties = planSceneBatchCopy.inputSchema()["properties"] as Map<String, Any>
        assertEquals(
            128,
            (planSceneBatchProperties.getValue("expectedSceneOrder") as Map<String, Any>)["maxItems"],
        )
        assertEquals(
            127,
            (planSceneBatchProperties.getValue("sourceSceneIndices") as Map<String, Any>)["maxItems"],
        )
        assertEquals(
            true,
            (planSceneBatchProperties.getValue("sourceSceneIndices") as Map<String, Any>)["uniqueItems"],
        )
        val fingerprint =
            (planSceneBatchProperties.getValue("expectedSceneOrder") as Map<String, Any>)["items"]
                as Map<String, Any>
        assertEquals(
            listOf("sceneIndex", "name", "clipCount", "colorRed", "colorGreen", "colorBlue"),
            fingerprint["required"],
        )
        assertFalse(planSceneBatchProperties.containsKey("confirmCopy"))

        val copyScenesBatchSchema = tools.first { it.name() == "bitwig_copy_scenes_batch" }.inputSchema()
        assertEquals(
            listOf(
                "expectedProjectName", "expectedTotalSceneCount", "expectedSceneOrder",
                "sourceSceneIndices", "destinationSceneIndex", "placement", "confirmCopy",
            ),
            copyScenesBatchSchema["required"],
        )
        val copySceneBatchProperties = copyScenesBatchSchema["properties"] as Map<String, Any>
        assertEquals(
            true,
            (copySceneBatchProperties.getValue("confirmCopy") as Map<String, Any>)["const"],
        )
        assertEquals(false, copyScenesBatchSchema["additionalProperties"])

        val moveScenesBatchSchema = tools.first { it.name() == "bitwig_move_scenes_batch" }.inputSchema()
        assertEquals(
            listOf(
                "expectedProjectName", "expectedTotalSceneCount", "expectedSceneOrder",
                "sourceSceneIndices", "destinationSceneIndex", "placement", "confirmMove",
            ),
            moveScenesBatchSchema["required"],
        )
        val moveSceneBatchProperties = moveScenesBatchSchema["properties"] as Map<String, Any>
        assertEquals(
            true,
            (moveSceneBatchProperties.getValue("confirmMove") as Map<String, Any>)["const"],
        )

        val deleteScene = tools.first { it.name() == "bitwig_delete_scene" }
        assertEquals(
            listOf("sceneIndex", "expectedName", "confirmDelete"),
            deleteScene.inputSchema()["required"],
        )

        val createCueMarker = tools.first { it.name() == "bitwig_create_cue_marker" }
        assertEquals(listOf("expectedPositionBeats"), createCueMarker.inputSchema()["required"])
        val renameCueMarker = tools.first { it.name() == "bitwig_rename_cue_marker" }
        assertEquals(
            listOf("markerIndex", "expectedName", "expectedPositionBeats", "name"),
            renameCueMarker.inputSchema()["required"],
        )
        val cueMarkerProperties = renameCueMarker.inputSchema()["properties"] as Map<String, Any>
        assertEquals(255, (cueMarkerProperties.getValue("markerIndex") as Map<String, Any>)["maximum"])
        val deleteCueMarker = tools.first { it.name() == "bitwig_delete_cue_marker" }
        val deleteCueMarkerProperties = deleteCueMarker.inputSchema()["properties"] as Map<String, Any>
        assertEquals(
            true,
            (deleteCueMarkerProperties.getValue("confirmDelete") as Map<String, Any>)["const"],
        )

        val launchClip = tools.first { it.name() == "bitwig_launch_clip" }
        assertEquals(
            listOf("trackIndex", "expectedChannelId", "sceneIndex"),
            launchClip.inputSchema()["required"],
        )
        val launchClipProperties = launchClip.inputSchema()["properties"] as Map<String, Any>
        assertTrue(launchClipProperties.containsKey("expectedClipName"))
        assertFalse((launchClip.inputSchema()["required"] as List<String>).contains("expectedClipName"))
        assertEquals(
            listOf("default", "none", "8", "4", "2", "1", "1/2", "1/4", "1/8", "1/16"),
            (launchClipProperties.getValue("quantization") as Map<String, Any>)["enum"],
        )
        assertEquals(
            listOf("default", "from_start", "continue_or_from_start", "continue_or_synced", "synced"),
            (launchClipProperties.getValue("launchMode") as Map<String, Any>)["enum"],
        )
        assertEquals("boolean", (launchClipProperties.getValue("alternativeSettings") as Map<String, Any>)["type"])
        assertEquals(1, (launchClip.inputSchema()["allOf"] as List<Map<String, Any>>).size)

        val launchScene = tools.first { it.name() == "bitwig_launch_scene" }
        assertEquals(listOf("sceneIndex", "expectedName"), launchScene.inputSchema()["required"])
        val launchSceneProperties = launchScene.inputSchema()["properties"] as Map<String, Any>
        assertTrue(launchSceneProperties.containsKey("quantization"))
        assertTrue(launchSceneProperties.containsKey("launchMode"))
        assertTrue(launchSceneProperties.containsKey("alternativeSettings"))
        assertEquals(1, (launchScene.inputSchema()["allOf"] as List<Map<String, Any>>).size)

        val launchLast = tools.first { it.name() == "bitwig_launch_last_track_clip" }
        assertEquals(listOf("trackIndex", "expectedChannelId"), launchLast.inputSchema()["required"])
        val launchLastProperties = launchLast.inputSchema()["properties"] as Map<String, Any>
        assertTrue(launchLastProperties.containsKey("quantization"))
        assertTrue(launchLastProperties.containsKey("launchMode"))
        assertFalse(launchLastProperties.containsKey("alternativeSettings"))

        val releaseScene = tools.first { it.name() == "bitwig_release_scene_launch" }
        assertEquals(listOf("sceneIndex", "expectedName"), releaseScene.inputSchema()["required"])
        val releaseSceneProperties = releaseScene.inputSchema()["properties"] as Map<String, Any>
        assertTrue(releaseSceneProperties.containsKey("alternativeSettings"))
        assertEquals(false, releaseScene.inputSchema()["additionalProperties"])

        val releaseClip = tools.first { it.name() == "bitwig_release_clip_launch" }
        assertEquals(
            listOf("trackIndex", "expectedChannelId", "sceneIndex", "expectedClipName"),
            releaseClip.inputSchema()["required"],
        )
        val releaseClipProperties = releaseClip.inputSchema()["properties"] as Map<String, Any>
        assertTrue(releaseClipProperties.containsKey("alternativeSettings"))
        assertEquals(false, releaseClip.inputSchema()["additionalProperties"])

        val stopTrackLauncher = tools.first { it.name() == "bitwig_stop_track_launcher" }
        assertEquals(
            listOf("trackIndex", "expectedChannelId"),
            stopTrackLauncher.inputSchema()["required"],
        )
        val stopTrackProperties = stopTrackLauncher.inputSchema()["properties"] as Map<String, Any>
        assertTrue(stopTrackProperties.containsKey("alternativeSettings"))
        assertEquals(false, stopTrackLauncher.inputSchema()["additionalProperties"])

        val stopLauncher = tools.first { it.name() == "bitwig_stop_launcher" }
        val stopLauncherProperties = stopLauncher.inputSchema()["properties"] as Map<String, Any>
        assertTrue(stopLauncherProperties.containsKey("alternativeSettings"))
        assertEquals(false, stopLauncher.inputSchema()["additionalProperties"])

        val recordClip = tools.first { it.name() == "bitwig_record_launcher_clip" }
        assertEquals(
            listOf("trackIndex", "expectedChannelId", "sceneIndex", "expectedSceneName", "confirmRecord"),
            recordClip.inputSchema()["required"],
        )
        val recordClipProperties = recordClip.inputSchema()["properties"] as Map<String, Any>
        assertEquals(true, (recordClipProperties.getValue("confirmRecord") as Map<String, Any>)["const"])

        val trackAudition = tools.first { it.name() == "bitwig_audition_track_notes" }
        assertEquals(
            listOf("trackIndex", "expectedChannelId", "notes"),
            trackAudition.inputSchema()["required"],
        )
        assertEquals(false, trackAudition.inputSchema()["additionalProperties"])
        val trackAuditionProperties = trackAudition.inputSchema()["properties"] as Map<String, Any>
        assertEquals(
            250,
            (trackAuditionProperties.getValue("durationMilliseconds") as Map<String, Any>)["minimum"],
        )
        assertEquals(
            30_000,
            (trackAuditionProperties.getValue("durationMilliseconds") as Map<String, Any>)["maximum"],
        )
        val auditionNotes = trackAuditionProperties.getValue("notes") as Map<String, Any>
        assertEquals(1, auditionNotes["minItems"])
        assertEquals(16, auditionNotes["maxItems"])
        assertEquals(true, auditionNotes["uniqueItems"])
        val auditionNote = auditionNotes.getValue("items") as Map<String, Any>
        assertEquals(listOf("pitch", "velocity"), auditionNote["required"])
        assertEquals(false, auditionNote["additionalProperties"])
        val auditionNoteProperties = auditionNote.getValue("properties") as Map<String, Any>
        assertEquals(0, (auditionNoteProperties.getValue("pitch") as Map<String, Any>)["minimum"])
        assertEquals(127, (auditionNoteProperties.getValue("pitch") as Map<String, Any>)["maximum"])
        assertEquals(1, (auditionNoteProperties.getValue("velocity") as Map<String, Any>)["minimum"])
        assertEquals(127, (auditionNoteProperties.getValue("velocity") as Map<String, Any>)["maximum"])

        val stopTrackAudition = tools.first { it.name() == "bitwig_stop_track_note_audition" }
        assertEquals(
            listOf("sessionId", "expectedChannelId", "expectedStatus"),
            stopTrackAudition.inputSchema()["required"],
        )
        assertEquals(false, stopTrackAudition.inputSchema()["additionalProperties"])
        val stopTrackAuditionProperties = stopTrackAudition.inputSchema()["properties"] as Map<String, Any>
        assertEquals(
            listOf("preparing", "active", "release_pending"),
            (stopTrackAuditionProperties.getValue("expectedStatus") as Map<String, Any>)["enum"],
        )

        val copyClip = tools.first { it.name() == "bitwig_copy_launcher_clip" }
        assertEquals(
            listOf(
                "sourceTrackIndex", "expectedSourceChannelId", "sourceSceneIndex", "expectedSourceSceneName",
                "expectedSourceClipName", "destinationTrackIndex", "expectedDestinationChannelId",
                "destinationSceneIndex", "expectedDestinationSceneName",
            ),
            copyClip.inputSchema()["required"],
        )
        val copyProperties = copyClip.inputSchema()["properties"] as Map<String, Any>
        assertEquals(63, (copyProperties.getValue("destinationTrackIndex") as Map<String, Any>)["maximum"])
        assertEquals(127, (copyProperties.getValue("destinationSceneIndex") as Map<String, Any>)["maximum"])

        val deleteClip = tools.first { it.name() == "bitwig_delete_launcher_clip" }
        assertEquals(
            listOf(
                "trackIndex", "expectedChannelId", "sceneIndex", "expectedSceneName", "expectedClipName",
                "confirmDelete",
            ),
            deleteClip.inputSchema()["required"],
        )
        val deleteClipProperties = deleteClip.inputSchema()["properties"] as Map<String, Any>
        assertEquals(true, (deleteClipProperties.getValue("confirmDelete") as Map<String, Any>)["const"])

        val clipColor = tools.first { it.name() == "bitwig_set_launcher_clip_color" }
        assertEquals(
            listOf(
                "trackIndex", "expectedChannelId", "sceneIndex", "expectedSceneName", "expectedClipName",
                "red", "green", "blue",
            ),
            clipColor.inputSchema()["required"],
        )
        val clipColorProperties = clipColor.inputSchema()["properties"] as Map<String, Any>
        assertEquals(127, (clipColorProperties.getValue("sceneIndex") as Map<String, Any>)["maximum"])
        assertEquals(1.0, (clipColorProperties.getValue("green") as Map<String, Any>)["maximum"])

        val clipWrite = tools.first { it.name() == "bitwig_write_note_clip" }
        assertEquals(listOf("target", "stepSizeBeats", "notes"), clipWrite.inputSchema()["required"])
        val properties = clipWrite.inputSchema()["properties"] as Map<String, Any>
        val notes = properties.getValue("notes") as Map<String, Any>
        assertEquals(2_048, notes["maxItems"])
        val tuple = notes.getValue("items") as Map<String, Any>
        assertEquals(3, tuple["minItems"])
        assertEquals(5, tuple["maxItems"])
        val expressions = properties.getValue("noteExpressions") as Map<String, Any>
        assertEquals(2_048, expressions["maxItems"])
        val expression = expressions.getValue("items") as Map<String, Any>
        assertEquals(listOf("noteIndex"), expression["required"])
        assertEquals(16, (expression["anyOf"] as List<Map<String, Any>>).size)
        val expressionProperties = expression.getValue("properties") as Map<String, Any>
        assertEquals(1.0, (expressionProperties.getValue("chance") as Map<String, Any>)["maximum"])
        assertEquals(-96.0, (expressionProperties.getValue("transpose") as Map<String, Any>)["minimum"])
        assertEquals(
            listOf(
                "always", "first", "not_first", "prev", "not_prev", "prev_channel",
                "not_prev_channel", "prev_key", "not_prev_key", "fill", "not_fill",
            ),
            (expressionProperties.getValue("occurrence") as Map<String, Any>)["enum"],
        )
        assertEquals(
            mapOf(
                "recurrenceLength" to listOf("recurrenceMask"),
                "recurrenceMask" to listOf("recurrenceLength"),
            ),
            expression["dependentRequired"],
        )
    }

    @Test
    @Suppress("UNCHECKED_CAST")
    fun `publishes declarative song workflow schemas`() {
        val tools = bitwigTools(BitwigBridgeClient(host = "127.0.0.1", port = 1)).map { it.tool() }
        val plan = tools.first { it.name() == "bitwig_plan_song_workflow" }
        val verify = tools.first { it.name() == "bitwig_verify_song_workflow" }

        assertEquals(plan.inputSchema(), verify.inputSchema())
        assertEquals(listOf("projectName"), plan.inputSchema()["required"])
        assertEquals(false, plan.inputSchema()["additionalProperties"])
        val properties = plan.inputSchema()["properties"] as Map<String, Any>
        val tracks = properties.getValue("tracks") as Map<String, Any>
        assertEquals(64, tracks["maxItems"])
        val track = tracks.getValue("items") as Map<String, Any>
        assertEquals(listOf("key", "name", "type"), track["required"])
        val trackProperties = track.getValue("properties") as Map<String, Any>
        assertTrue(trackProperties.keys.containsAll(listOf("colorRed", "colorGreen", "colorBlue")))
        val colorDependencies = mapOf(
            "colorRed" to listOf("colorGreen", "colorBlue"),
            "colorGreen" to listOf("colorRed", "colorBlue"),
            "colorBlue" to listOf("colorRed", "colorGreen"),
        )
        assertEquals(
            colorDependencies + mapOf(
                "groupExpanded" to listOf("expectedChannelId"),
                "performanceRouting" to listOf("expectedChannelId"),
            ),
            track["dependentRequired"],
        )
        assertEquals("boolean", (trackProperties.getValue("groupExpanded") as Map<String, Any>)["type"])
        val performanceRouting = trackProperties.getValue("performanceRouting") as Map<String, Any>
        assertEquals(1, performanceRouting["minProperties"])
        assertEquals(false, performanceRouting["additionalProperties"])
        val performanceRoutingProperties = performanceRouting.getValue("properties") as Map<String, Any>
        assertEquals(
            listOf("A", "B", "AB"),
            (performanceRoutingProperties.getValue("crossFadeMode") as Map<String, Any>)["enum"],
        )
        assertTrue(performanceRoutingProperties.containsKey("effectTrackPreFader"))
        assertTrue(
            ((trackProperties.getValue("parentKey") as Map<String, Any>)["description"] as String)
                .contains("existing observed group track"),
        )
        assertEquals(
            listOf("audio", "instrument", "effect", "group"),
            (trackProperties.getValue("type") as Map<String, Any>)["enum"],
        )
        val devices = trackProperties.getValue("devices") as Map<String, Any>
        val device = devices.getValue("items") as Map<String, Any>
        assertEquals(listOf("expectedDeviceName", "expectedDeviceType"), device["required"])
        val deviceProperties = device.getValue("properties") as Map<String, Any>
        assertTrue(deviceProperties.keys.containsAll(listOf(
            "presetName",
            "expectedPresetName",
            "enabled",
            "remoteControls",
            "parameters",
        )))
        val remoteControls = deviceProperties.getValue("remoteControls") as Map<String, Any>
        assertEquals(64, remoteControls["maxItems"])
        val remoteControl = remoteControls.getValue("items") as Map<String, Any>
        assertEquals(
            listOf(
                "pageIndex",
                "expectedPageName",
                "parameterIndex",
                "expectedParameterName",
                "valueNormalized",
            ),
            remoteControl["required"],
        )
        val semanticParameters = deviceProperties.getValue("parameters") as Map<String, Any>
        assertEquals(512, semanticParameters["maxItems"])
        val semanticParameter = semanticParameters.getValue("items") as Map<String, Any>
        assertEquals(listOf("parameterSemanticAlias", "valueNormalized"), semanticParameter["required"])
        val clips = trackProperties.getValue("clips") as Map<String, Any>
        assertEquals(128, clips["maxItems"])
        val clip = clips.getValue("items") as Map<String, Any>
        assertEquals(listOf("sceneKey", "name", "lengthBeats"), clip["required"])
        val clipProperties = clip.getValue("properties") as Map<String, Any>
        val notes = clipProperties.getValue("notes") as Map<String, Any>
        assertEquals(2_048, notes["maxItems"])
        val noteExpressions = clipProperties.getValue("noteExpressions") as Map<String, Any>
        assertEquals(2_048, noteExpressions["maxItems"])
        val noteExpression = noteExpressions.getValue("items") as Map<String, Any>
        assertEquals(listOf("noteIndex"), noteExpression["required"])
        val noteExpressionProperties = noteExpression.getValue("properties") as Map<String, Any>
        assertTrue(noteExpressionProperties.keys.containsAll(listOf(
            "pressure", "timbre", "chance", "occurrence", "recurrenceLength", "recurrenceMask",
            "repeatCount", "muted",
        )))
        assertTrue((noteExpressions.getValue("description") as String).contains("Song Workflow verifies"))
        val scenes = properties.getValue("scenes") as Map<String, Any>
        val scene = scenes.getValue("items") as Map<String, Any>
        assertEquals(colorDependencies, scene["dependentRequired"])
        val sceneProperties = scene.getValue("properties") as Map<String, Any>
        assertEquals(1.0, (sceneProperties.getValue("colorBlue") as Map<String, Any>)["maximum"])
        val master = properties.getValue("master") as Map<String, Any>
        assertEquals(colorDependencies, master["dependentRequired"])
        val masterProperties = master.getValue("properties") as Map<String, Any>
        assertTrue(masterProperties.keys.containsAll(listOf("colorRed", "colorGreen", "colorBlue")))
        val transport = properties.getValue("transport") as Map<String, Any>
        val transportProperties = transport.getValue("properties") as Map<String, Any>
        assertEquals(20.0, (transportProperties.getValue("tempoBpm") as Map<String, Any>)["minimum"])
        assertEquals(666.0, (transportProperties.getValue("tempoBpm") as Map<String, Any>)["maximum"])
        val automationWrite = properties.getValue("automationWrite") as Map<String, Any>
        assertEquals(1, automationWrite["minProperties"])
        assertEquals(false, automationWrite["additionalProperties"])
        val automationWriteProperties = automationWrite.getValue("properties") as Map<String, Any>
        assertEquals(
            listOf("latch", "touch", "write"),
            (automationWriteProperties.getValue("mode") as Map<String, Any>)["enum"],
        )
        assertTrue(automationWriteProperties.keys.containsAll(listOf("arrangerEnabled", "launcherEnabled")))
        val recordingQuantization = properties.getValue("recordingQuantization") as Map<String, Any>
        assertEquals(1, recordingQuantization["minProperties"])
        val recordingQuantizationProperties = recordingQuantization.getValue("properties") as Map<String, Any>
        assertEquals(
            listOf("OFF", "1/32", "1/16", "1/8", "1/4"),
            (recordingQuantizationProperties.getValue("grid") as Map<String, Any>)["enum"],
        )
        assertTrue(recordingQuantizationProperties.containsKey("quantizeNoteLength"))
        val cue = properties.getValue("cue") as Map<String, Any>
        assertEquals(1, cue["minProperties"])
        assertEquals(false, cue["additionalProperties"])
        val cueProperties = cue.getValue("properties") as Map<String, Any>
        assertEquals(0.0, (cueProperties.getValue("volumeNormalized") as Map<String, Any>)["minimum"])
        assertEquals(1.0, (cueProperties.getValue("mixNormalized") as Map<String, Any>)["maximum"])
        val globalTrackStates = properties.getValue("globalTrackStates") as Map<String, Any>
        assertEquals(1, globalTrackStates["minProperties"])
        assertEquals(false, globalTrackStates["additionalProperties"])
        val globalTrackStateProperties = globalTrackStates.getValue("properties") as Map<String, Any>
        assertEquals(
            setOf("hasSoloedTracks", "hasMutedTracks", "hasArmedTracks"),
            globalTrackStateProperties.keys,
        )
        globalTrackStateProperties.values.forEach { field ->
            assertEquals(false, (field as Map<String, Any>)["const"])
        }

        val execute = tools.first { it.name() == "bitwig_execute_song_workflow_step" }
        assertEquals(
            listOf("blueprint", "executionKey", "expectedPlanDigest", "confirmExecute"),
            execute.inputSchema()["required"],
        )
        val executeProperties = execute.inputSchema()["properties"] as Map<String, Any>
        assertEquals(plan.inputSchema(), executeProperties.getValue("blueprint"))
        assertEquals(true, (executeProperties.getValue("confirmExecute") as Map<String, Any>)["const"])
        assertEquals(32, (executeProperties.getValue("maximumActions") as Map<String, Any>)["maximum"])
        assertEquals(
            "^[0-9a-fA-F]{64}$",
            (executeProperties.getValue("expectedPlanDigest") as Map<String, Any>)["pattern"],
        )

        val runs = tools.first { it.name() == "bitwig_get_song_workflow_runs" }
        val runProperties = runs.inputSchema()["properties"] as Map<String, Any>
        assertEquals(100, (runProperties.getValue("maximumRuns") as Map<String, Any>)["maximum"])
        assertEquals(mapOf("required" to listOf("runId", "executionKey")), runs.inputSchema()["not"])
        assertTrue(SongWorkflowActionDispatcher.BRIDGE_METHODS.keys.all { actionTool ->
            tools.any { it.name() == actionTool }
        })
    }

    @Test
    fun `publishes strict launcher performance cue schemas`() {
        val tools = bitwigTools(BitwigBridgeClient(host = "127.0.0.1", port = 1)).map { it.tool() }
        val plan = tools.first { it.name() == "bitwig_plan_launcher_performance_cue" }
        assertEquals(listOf("projectName", "cueName", "actions"), plan.inputSchema()["required"])
        assertEquals(false, plan.inputSchema()["additionalProperties"])
        val planProperties = plan.inputSchema()["properties"] as Map<String, Any>
        assertEquals(
            mapOf(
                "expectedTransportPlaying" to listOf("expectedTransportRecording"),
                "expectedTransportRecording" to listOf("expectedTransportPlaying"),
                "expectedTransportPositionBeats" to
                    listOf("expectedTransportPlaying", "expectedTransportRecording"),
            ),
            plan.inputSchema()["dependentRequired"],
        )
        assertTrue(planProperties.containsKey("expectedMasterRecordingActive"))
        val actions = planProperties.getValue("actions") as Map<String, Any>
        assertEquals(1, actions["minItems"])
        assertEquals(64, actions["maxItems"])
        val actionItem = actions.getValue("items") as Map<String, Any>
        val variants = actionItem.getValue("oneOf") as List<Map<String, Any>>
        assertEquals(15, variants.size)
        val actionTypes = variants.map { variant ->
            val properties = variant.getValue("properties") as Map<String, Any>
            (properties.getValue("type") as Map<String, Any>).getValue("const") as String
        }
        assertEquals(
            listOf(
                "launch_scene", "launch_clip", "launch_last_track_clip",
                "release_scene_launch", "release_clip_launch",
                "stop_track_launcher", "stop_launcher",
                "return_track_to_arrangement", "return_all_to_arrangement",
                "transport_set_position", "transport_play", "transport_record", "transport_stop",
                "master_recording_start", "master_recording_stop",
            ),
            actionTypes,
        )
        val launchClip = variants[1]
        assertEquals(
            listOf("type", "trackIndex", "expectedChannelId", "sceneIndex", "expectedClipName"),
            launchClip["required"],
        )
        assertEquals(1, (launchClip["allOf"] as List<Map<String, Any>>).size)
        assertEquals(false, launchClip["additionalProperties"])

        val execute = tools.first { it.name() == "bitwig_execute_launcher_performance_cue" }
        assertEquals(
            listOf("cue", "executionKey", "expectedPlanDigest", "confirmExecute"),
            execute.inputSchema()["required"],
        )
        val executeProperties = execute.inputSchema()["properties"] as Map<String, Any>
        assertEquals(plan.inputSchema(), executeProperties.getValue("cue"))
        assertEquals(true, (executeProperties.getValue("confirmExecute") as Map<String, Any>)["const"])
        assertEquals(
            true,
            (executeProperties.getValue("confirmDestructiveActions") as Map<String, Any>)["const"],
        )
        val positionAction = variants[9]
        assertEquals(listOf("type", "positionBeats"), positionAction["required"])
        val positionProperties = positionAction.getValue("properties") as Map<String, Any>
        assertEquals(
            10_000_000.0,
            (positionProperties.getValue("positionBeats") as Map<String, Any>)["maximum"],
        )
        val recordAction = variants[11]
        assertEquals(listOf("type", "confirmRecord"), recordAction["required"])
        val recordProperties = recordAction.getValue("properties") as Map<String, Any>
        assertEquals(true, (recordProperties.getValue("confirmRecord") as Map<String, Any>)["const"])
        val masterStart = variants[13]
        assertEquals(listOf("type", "confirmStart"), masterStart["required"])
        val masterStop = variants[14]
        assertEquals(
            listOf("type", "expectedMinimumDurationMilliseconds", "confirmStop"),
            masterStop["required"],
        )
        assertEquals(
            "^[0-9a-fA-F]{64}$",
            (executeProperties.getValue("expectedPlanDigest") as Map<String, Any>)["pattern"],
        )
        val runs = tools.first { it.name() == "bitwig_get_launcher_performance_runs" }
        assertEquals(mapOf("required" to listOf("runId", "executionKey")), runs.inputSchema()["not"])
        assertTrue(LauncherPerformanceActionDispatcher.BRIDGE_METHODS.keys.all { actionTool ->
            tools.any { it.name() == actionTool }
        })
    }
}
