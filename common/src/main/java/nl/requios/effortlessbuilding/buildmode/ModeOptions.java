package nl.requios.effortlessbuilding.buildmode;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import nl.requios.effortlessbuilding.buildpipeline.BuildAnchor;
import nl.requios.effortlessbuilding.AllIcons;
import nl.requios.effortlessbuilding.network.PacketHandler;
import nl.requios.effortlessbuilding.network.UndoPacket;
import nl.requios.effortlessbuilding.network.RedoPacket;

public class ModeOptions {

	private static ActionEnum buildSpeed = ActionEnum.NORMAL_SPEED;
	private static ActionEnum fill = ActionEnum.FULL;
	private static ActionEnum cubeFill = ActionEnum.CUBE_FULL;
	private static ActionEnum raisedEdge = ActionEnum.SHORT_EDGE;
	private static ActionEnum lineThickness = ActionEnum.THICKNESS_1;
	private static ActionEnum circleStart = ActionEnum.CIRCLE_START_CORNER;
	private static ActionEnum orientation = ActionEnum.HORIZONTAL;

	public static ActionEnum getOptionSetting(OptionEnum option) {
		switch (option) {
			case BUILD_SPEED:
				return getBuildSpeed();
			case FILL:
				return getFill();
			case CUBE_FILL:
				return getCubeFill();
			case RAISED_EDGE:
				return getRaisedEdge();
			case LINE_THICKNESS:
				return getLineThickness();
			case CIRCLE_START:
				return getCircleStart();
			case ORIENTATION:
				return getOrientation();
			default:
				return null;
		}
	}

	public static ActionEnum getBuildSpeed() {
		return buildSpeed;
	}

	public static ActionEnum getFill() {
		return fill;
	}

	public static ActionEnum getCubeFill() {
		return cubeFill;
	}

	public static ActionEnum getRaisedEdge() {
		return raisedEdge;
	}

	public static ActionEnum getLineThickness() {
		return lineThickness;
	}

	public static ActionEnum getCircleStart() {
		return circleStart;
	}

	public static ActionEnum getOrientation() {
		return orientation;
	}

	// Called server-side before recalculating block positions from a packet.
	public static void applyForCalculation(ActionEnum fill, ActionEnum cubeFill, ActionEnum raisedEdge, ActionEnum circleStart, ActionEnum orientation) {
		ModeOptions.fill = fill;
		ModeOptions.cubeFill = cubeFill;
		ModeOptions.raisedEdge = raisedEdge;
		ModeOptions.circleStart = circleStart;
		ModeOptions.orientation = orientation;
	}

	public static void performAction(Player player, ActionEnum action) {
		if (action == null) return;

		switch (action) {
			case UNDO -> PacketHandler.sendToServer(new UndoPacket());
			case REDO -> PacketHandler.sendToServer(new RedoPacket());

			case CYCLE_REPLACE_MODE -> BuildSettings.CLIENT.cycleReplaceMode();
			case ANCHOR -> BuildAnchor.toggle();

			case NORMAL_SPEED -> buildSpeed = ActionEnum.NORMAL_SPEED;
			case FAST_SPEED -> buildSpeed = ActionEnum.FAST_SPEED;

			case FULL -> fill = ActionEnum.FULL;
			case HOLLOW -> fill = ActionEnum.HOLLOW;

			case CUBE_FULL -> cubeFill = ActionEnum.CUBE_FULL;
			case CUBE_HOLLOW -> cubeFill = ActionEnum.CUBE_HOLLOW;
			case CUBE_SKELETON -> cubeFill = ActionEnum.CUBE_SKELETON;

			case SHORT_EDGE -> raisedEdge = ActionEnum.SHORT_EDGE;
			case LONG_EDGE -> raisedEdge = ActionEnum.LONG_EDGE;

			case THICKNESS_1 -> lineThickness = ActionEnum.THICKNESS_1;
			case THICKNESS_3 -> lineThickness = ActionEnum.THICKNESS_3;
			case THICKNESS_5 -> lineThickness = ActionEnum.THICKNESS_5;

			case CIRCLE_START_CENTER -> circleStart = ActionEnum.CIRCLE_START_CENTER;
			case CIRCLE_START_CORNER -> circleStart = ActionEnum.CIRCLE_START_CORNER;

			case HORIZONTAL -> orientation = ActionEnum.HORIZONTAL;
			case VERTICAL -> orientation = ActionEnum.VERTICAL;

			default -> {}
		}

		// Show action bar message for mode/option changes (not for screen-opening or undo/redo actions)
		if (player.level().isClientSide()
				&& action != ActionEnum.OPEN_MODIFIER_SETTINGS
				&& action != ActionEnum.OPEN_SERVER_CONFIG
				&& action != ActionEnum.OPEN_CLIENT_CONFIG
				&& action != ActionEnum.PREVIOUS_BUILD_MODE
				&& action != ActionEnum.DISABLE_BUILD_MODE_TOGGLE
				&& action != ActionEnum.ANCHOR
				&& action != ActionEnum.UNDO
				&& action != ActionEnum.REDO) {
			player.displayClientMessage(Component.translatable(action.getNameKey()), true);
		}
	}

	public enum ActionEnum {
		UNDO("undo", AllIcons.I_UNDO),
		REDO("redo", AllIcons.I_REDO),
		OPEN_MODIFIER_SETTINGS("open_modifier_settings", AllIcons.I_MODIFIERS),
		PREVIOUS_BUILD_MODE("previous_build_mode", AllIcons.I_SINGLE),
		DISABLE_BUILD_MODE_TOGGLE("disable_build_mode_toggle", AllIcons.I_DISABLE),

		ANCHOR("anchor", AllIcons.I_ANCHOR),

		CYCLE_REPLACE_MODE("cycle_replace_mode", AllIcons.I_REPLACE),
		REPLACE_ONLY_AIR("replace_only_air", AllIcons.I_REPLACE_AIR),
		REPLACE_BLOCKS_AND_AIR("replace_blocks_and_air", AllIcons.I_REPLACE_BLOCKS_AND_AIR),
		REPLACE_ONLY_BLOCKS("replace_only_blocks", AllIcons.I_REPLACE_BLOCKS),
		REPLACE_FILTERED_BY_OFFHAND("replace_filtered_by_offhand", AllIcons.I_REPLACE_OFFHAND_FILTERED),

		NORMAL_SPEED("normal_speed", AllIcons.I_NORMAL_SPEED),
		FAST_SPEED("fast_speed", AllIcons.I_FAST_SPEED),

		FULL("full", AllIcons.I_FILLED),
		HOLLOW("hollow", AllIcons.I_HOLLOW),

		CUBE_FULL("full", AllIcons.I_CUBE_FILLED),
		CUBE_HOLLOW("hollow", AllIcons.I_CUBE_HOLLOW),
		CUBE_SKELETON("skeleton", AllIcons.I_CUBE_SKELETON),

		SHORT_EDGE("short_edge", AllIcons.I_SHORT_EDGE),
		LONG_EDGE("long_edge", AllIcons.I_LONG_EDGE),

		THICKNESS_1("thickness_1", AllIcons.I_THICKNESS_1),
		THICKNESS_3("thickness_3", AllIcons.I_THICKNESS_3),
		THICKNESS_5("thickness_5", AllIcons.I_THICKNESS_5),

		CIRCLE_START_CORNER("start_corner", AllIcons.I_CIRCLE_START_CORNER),
		CIRCLE_START_CENTER("start_center", AllIcons.I_CIRCLE_START_CENTER),

		HORIZONTAL("horizontal", AllIcons.I_ORIENTATION_HORIZONTAL),
		VERTICAL("vertical", AllIcons.I_ORIENTATION_VERTICAL),

		OPEN_SERVER_CONFIG("open_server_config", AllIcons.I_SERVER_SETTINGS),
		OPEN_CLIENT_CONFIG("open_client_config", AllIcons.I_CLIENT_SETTINGS);

		public String name;
		public AllIcons icon;

		ActionEnum(String name, AllIcons icon) {
			this.name = name;
			this.icon = icon;
		}
		
		public String getName() {
			return name;
		}
		
		public String getNameKey() {
			return "effortlessbuilding.action." + name;
		}
		
		public String getDescriptionKey() {
			return "effortlessbuilding.action." + name + ".description";
		}
	}

	public enum OptionEnum {
		BUILD_SPEED("effortlessbuilding.action.build_speed", ActionEnum.NORMAL_SPEED, ActionEnum.FAST_SPEED),
		FILL("effortlessbuilding.action.filling", ActionEnum.FULL, ActionEnum.HOLLOW),
		CUBE_FILL("effortlessbuilding.action.filling", ActionEnum.CUBE_FULL, ActionEnum.CUBE_HOLLOW, ActionEnum.CUBE_SKELETON),
		RAISED_EDGE("effortlessbuilding.action.raised_edge", ActionEnum.SHORT_EDGE, ActionEnum.LONG_EDGE),
		LINE_THICKNESS("effortlessbuilding.action.thickness", ActionEnum.THICKNESS_1, ActionEnum.THICKNESS_3, ActionEnum.THICKNESS_5),
		CIRCLE_START("effortlessbuilding.action.circle_start", ActionEnum.CIRCLE_START_CORNER, ActionEnum.CIRCLE_START_CENTER),
		ORIENTATION("effortlessbuilding.action.orientation", ActionEnum.HORIZONTAL, ActionEnum.VERTICAL);

		public String name;
		public ActionEnum[] actions;

		OptionEnum(String name, ActionEnum... actions) {
			this.name = name;
			this.actions = actions;
		}
	}
}
