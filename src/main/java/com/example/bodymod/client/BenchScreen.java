package com.example.bodymod.client;

import java.util.ArrayList;
import java.util.List;

import com.example.bodymod.BenchActionPayload;
import com.example.bodymod.BodySlot;
import com.example.bodymod.Implant;
import com.example.bodymod.ModItems;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

/** Меню верстака: фигура тела слева, список подходящих имплантов справа. */
public class BenchScreen extends Screen {
	private static final int W = 360;
	private static final int H = 222;
	private static final int ROW_H = 22;
	private static final int VISIBLE_ROWS = 7;

	private String[] state;
	private int selected = -1; // индекс BodySlot
	private int scroll = 0;
	private int left;
	private int top;

	public BenchScreen(String[] state) {
		super(Text.translatable("block.bodymod.augment_bench"));
		this.state = state;
	}

	public static String[] parse(String csv) {
		String[] parts = csv.split(",", -1);
		String[] result = new String[BodySlot.values().length];
		for (int i = 0; i < result.length; i++) {
			result[i] = i < parts.length ? parts[i] : "";
		}
		return result;
	}

	public void setState(String[] state) {
		this.state = state;
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	@Override
	protected void init() {
		left = (width - W) / 2;
		top = (height - H) / 2;
	}

	// ---------- геометрия ----------

	/** {x, y, w, h} части тела на экране. */
	private int[] partRect(BodySlot slot) {
		int cx = left + 90;
		int fy = top + 34;
		return switch (slot) {
			case HEAD -> new int[] { cx - 14, fy, 28, 28 };
			case TORSO -> new int[] { cx - 18, fy + 30, 36, 56 };
			case RIGHT_ARM -> new int[] { cx - 38, fy + 30, 18, 56 };
			case LEFT_ARM -> new int[] { cx + 20, fy + 30, 18, 56 };
			case RIGHT_LEG -> new int[] { cx - 18, fy + 88, 17, 52 };
			case LEFT_LEG -> new int[] { cx + 1, fy + 88, 17, 52 };
			case SPINE -> new int[] { cx - 8, fy + 56, 16, 28 };
		};
	}

	private static boolean in(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	/** Индекс слота под курсором (позвоночник лежит поверх торса, поэтому ищем с конца). */
	private int slotAt(double mx, double my) {
		BodySlot[] slots = BodySlot.values();
		for (int i = slots.length - 1; i >= 0; i--) {
			int[] r = partRect(slots[i]);
			if (in(mx, my, r[0], r[1], r[2], r[3])) {
				return i;
			}
		}
		return -1;
	}

	private int listX() {
		return left + 180;
	}

	private int listY() {
		return top + 34;
	}

	private int listW() {
		return W - 190;
	}

	private int[] removeAllRect() {
		return new int[] { left + 10, top + H - 28, 140, 18 };
	}

	// ---------- данные ----------

	private Implant installedIn(int slotIndex) {
		String name = state[slotIndex];
		return name.isEmpty() ? null : Implant.byName(name);
	}

	/** Строки списка для выбранного слота: null = «снять имплант». */
	private List<Implant> rows() {
		List<Implant> rows = new ArrayList<>();
		if (selected < 0) {
			return rows;
		}
		BodySlot slot = BodySlot.values()[selected];
		if (installedIn(selected) != null) {
			rows.add(null);
		}
		for (Implant implant : Implant.values()) {
			if (implant.kind == slot.kind) {
				rows.add(implant);
			}
		}
		return rows;
	}

	private int count(Implant implant) {
		if (client == null || client.player == null) {
			return 0;
		}
		PlayerInventory inv = client.player.getInventory();
		Item item = ModItems.get(implant);
		int n = 0;
		for (int i = 0; i < inv.size(); i++) {
			ItemStack stack = inv.getStack(i);
			if (stack.isOf(item)) {
				n += stack.getCount();
			}
		}
		return n;
	}

	private boolean creative() {
		return client != null && client.player != null && client.player.isCreative();
	}

	private void send(int slot, String implant) {
		ClientPlayNetworking.send(new BenchActionPayload(slot, implant));
	}

	// ---------- отрисовка ----------

	@Override
	public void render(DrawContext ctx, int mx, int my, float delta) {
		super.render(ctx, mx, my, delta);

		// панель
		ctx.fill(left, top, left + W, top + H, 0xEE12141C);
		ctx.drawBorder(left, top, W, H, 0xFF3C8CFF);
		ctx.drawText(textRenderer, title, left + 10, top + 8, 0xFF7FD4FF, true);
		ctx.fill(left + 8, top + 22, left + W - 8, top + 23, 0xFF2A3350);

		ItemStack hoverStack = null;
		List<Text> hoverText = null;

		// фигура
		BodySlot[] slots = BodySlot.values();
		int hoverIdx = slotAt(mx, my);
		for (int i = 0; i < slots.length; i++) {
			int[] r = partRect(slots[i]);
			boolean hovered = i == hoverIdx;
			Implant implant = installedIn(i);

			int bg = i == selected ? 0xFF2A6FB0 : hovered ? 0xFF3A4060 : 0xFF2A2D3A;
			int border = i == selected ? 0xFF7FD4FF : implant != null ? 0xFF55FF55 : 0xFF555566;
			ctx.fill(r[0], r[1], r[0] + r[2], r[1] + r[3], bg);
			ctx.drawBorder(r[0], r[1], r[2], r[3], border);

			if (implant != null) {
				int iconY = slots[i] == BodySlot.TORSO ? r[1] + 5 : r[1] + r[3] / 2 - 8;
				ctx.drawItem(new ItemStack(ModItems.get(implant)), r[0] + r[2] / 2 - 8, iconY);
			}

			if (hovered) {
				hoverText = new ArrayList<>();
				hoverText.add(slots[i].displayName());
				hoverText.add(implant != null
						? implant.displayName()
						: Text.translatable("bodymod.status.empty"));
				Text key = BodyModClient.keyFor(slots[i]);
				if (key != null && implant != null && implant.ability != com.example.bodymod.Ability.NONE) {
					hoverText.add(Text.translatable("bodymod.gui.key", key));
				}
			}
		}

		// кнопка «снять всё»
		int[] ra = removeAllRect();
		boolean raHover = in(mx, my, ra[0], ra[1], ra[2], ra[3]);
		ctx.fill(ra[0], ra[1], ra[0] + ra[2], ra[1] + ra[3], raHover ? 0xFF7A2A2A : 0xFF4A2024);
		ctx.drawBorder(ra[0], ra[1], ra[2], ra[3], 0xFFAA4444);
		Text raText = Text.translatable("bodymod.gui.remove_all");
		ctx.drawText(textRenderer, raText, ra[0] + (ra[2] - textRenderer.getWidth(raText)) / 2, ra[1] + 5, 0xFFFFFFFF, true);

		// правая часть: список
		int lx = listX();
		int ly = listY();
		int lw = listW();
		if (selected < 0) {
			ctx.drawText(textRenderer, Text.translatable("bodymod.gui.pick_slot"), lx, ly + 4, 0xFFAAAAAA, false);
		} else {
			BodySlot slot = slots[selected];
			ctx.drawText(textRenderer, slot.displayName(), lx, top + 28 - 2, 0xFFFFFFFF, true);

			List<Implant> rows = rows();
			int maxScroll = Math.max(0, rows.size() - VISIBLE_ROWS);
			scroll = Math.max(0, Math.min(scroll, maxScroll));

			Implant equipped = installedIn(selected);
			for (int n = 0; n < VISIBLE_ROWS; n++) {
				int idx = scroll + n;
				if (idx >= rows.size()) {
					break;
				}
				Implant implant = rows.get(idx);
				int ry = ly + n * ROW_H;
				boolean hovered = in(mx, my, lx, ry, lw, ROW_H - 2);

				if (implant == null) {
					ctx.fill(lx, ry, lx + lw, ry + ROW_H - 2, hovered ? 0xFF7A2A2A : 0xFF3A1E22);
					ctx.drawText(textRenderer, Text.translatable("bodymod.gui.remove"), lx + 8, ry + 6, 0xFFFF7777, true);
					continue;
				}

				boolean isEquipped = implant == equipped;
				int owned = count(implant);
				boolean available = creative() || owned > 0;

				int bg = isEquipped ? 0xFF1E4A2A : hovered && available ? 0xFF3A4060 : 0xFF23262F;
				ctx.fill(lx, ry, lx + lw, ry + ROW_H - 2, bg);
				if (isEquipped) {
					ctx.drawBorder(lx, ry, lw, ROW_H - 2, 0xFF55FF55);
				}
				ItemStack stack = new ItemStack(ModItems.get(implant));
				ctx.drawItem(stack, lx + 3, ry + 1);
				int color = available || isEquipped ? 0xFFFFFFFF : 0xFF777777;
				ctx.drawText(textRenderer, implant.displayName(), lx + 24, ry + 6, color, true);

				String right = isEquipped
						? Text.translatable("bodymod.gui.equipped").getString()
						: creative() ? "\u221E" : "x" + owned;
				ctx.drawText(textRenderer, right, lx + lw - 4 - textRenderer.getWidth(right), ry + 6,
						isEquipped ? 0xFF55FF55 : color, false);

				if (hovered) {
					hoverStack = stack;
				}
			}

			// полоса прокрутки
			if (rows.size() > VISIBLE_ROWS) {
				int trackH = VISIBLE_ROWS * ROW_H - 2;
				int barH = Math.max(12, trackH * VISIBLE_ROWS / rows.size());
				int barY = ly + (trackH - barH) * scroll / maxScroll;
				ctx.fill(lx + lw + 2, ly, lx + lw + 5, ly + trackH, 0xFF1A1D26);
				ctx.fill(lx + lw + 2, barY, lx + lw + 5, barY + barH, 0xFF5C8CFF);
			}

			ctx.drawText(textRenderer, Text.translatable("bodymod.gui.hint"), lx, top + H - 24, 0xFF888899, false);
		}

		// подсказки поверх всего
		if (hoverStack != null) {
			ctx.drawItemTooltip(textRenderer, hoverStack, mx, my);
		} else if (hoverText != null) {
			ctx.drawTooltip(textRenderer, hoverText, mx, my);
		}
	}

	// ---------- ввод ----------

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		if (button == 0) {
			// части тела
			int partIdx = slotAt(mx, my);
			if (partIdx >= 0) {
				selected = partIdx;
				scroll = 0;
				return true;
			}
			// снять всё
			int[] ra = removeAllRect();
			if (in(mx, my, ra[0], ra[1], ra[2], ra[3])) {
				send(-1, "");
				return true;
			}
			// строки списка
			if (selected >= 0) {
				List<Implant> rows = rows();
				for (int n = 0; n < VISIBLE_ROWS; n++) {
					int idx = scroll + n;
					if (idx >= rows.size()) {
						break;
					}
					int ry = listY() + n * ROW_H;
					if (in(mx, my, listX(), ry, listW(), ROW_H - 2)) {
						Implant implant = rows.get(idx);
						if (implant == null) {
							send(selected, "");
						} else if (implant != installedIn(selected) && (creative() || count(implant) > 0)) {
							send(selected, implant.name());
						}
						return true;
					}
				}
			}
		}
		return super.mouseClicked(mx, my, button);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double horizontalAmount, double verticalAmount) {
		if (selected >= 0) {
			int maxScroll = Math.max(0, rows().size() - VISIBLE_ROWS);
			scroll = Math.max(0, Math.min(maxScroll, scroll - (int) Math.signum(verticalAmount)));
			return true;
		}
		return super.mouseScrolled(mx, my, horizontalAmount, verticalAmount);
	}
}
