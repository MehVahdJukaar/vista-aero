package net.mehvahdjukaar.vista_aero.client;

import com.simibubi.create.content.trains.display.FlapDisplaySection;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

//copied form FlapDisplaySection & renderer
public class FlapTextLine {

    private Component component = Component.empty();
    private IntList text = new IntArrayList();
    private boolean[] spinning = new boolean[0];
    private int spinningTicks;

    public void setText(Component component) {
        if (component.equals(this.component)) {
            return;
        }
        this.component = component;
        IntList newText = new IntArrayList();
        component.getVisualOrderText().accept((charIndex, style, glyph) -> newText.add(glyph));

        boolean[] newSpinning = new boolean[newText.size()];

        for (int i = 0; i < newSpinning.length; i++) {
            newSpinning[i] = i >= this.spinning.length || this.spinning[i] || this.text.getInt(i) != newText.getInt(i);
        }

        this.spinning = newSpinning;
        this.text = newText;
        this.spinningTicks = 0;
    }

    public void tick(RandomSource randomSource) {
        if (this.spinningTicks <= getMaxTicks('a')) {
            this.spinningTicks++;
            if (this.spinningTicks < 2) {
                return;
            }

            for (int i = 0; i < this.spinning.length; i++) {
                int max = getMaxTicks(this.text.getInt(i));
                int increasingChance = Mth.clamp(8 - this.spinningTicks, 1, 10);
                boolean continueSpin = randomSource.nextInt(increasingChance * max / 4) != 0;
                this.spinning[i] &= continueSpin;
                if (i > 0 && randomSource.nextInt(3) > 0) {
                    this.spinning[i - 1] &= continueSpin;
                }

                if (i < spinning.length - 1 && randomSource.nextInt(3) > 0) {
                    this.spinning[i + 1] &= continueSpin;
                }

                if (this.spinningTicks > max) {
                    this.spinning[i] = false;
                }
            }
        }
    }


    public void draw(GuiGraphics graphics, Font font, int startX, int y, int lineIndex) {
        float time = AnimationTickHolder.getRenderTime();
        float speed;
        if (this.spinningTicks > 5 && this.spinningTicks < 20) {
            speed = 1.75f;
        } else {
            speed = 2.5f;
        }
        int[] x = {startX};
        int[] index = {0};
        component.getVisualOrderText().accept((charIndex, style, glyph) -> {
            int i = index[0]++;
            int glyphWidth = font.width(FormattedCharSequence.codepoint(glyph, style));
            int color = 0xffffffff;
            if (this.spinning[i]) {
                float cycle = time / speed + i * 16.83f + lineIndex * 0.75f;
                float partial = cycle % 1;
                String[] cyclingOptions = getCyclingOptions(glyph);
                char cyclingGlyph = cyclingOptions[(int) cycle % cyclingOptions.length].charAt(0);
                if (partial > 0.5f) {
                    glyph = (partial > 0.75f ? '_' : '-');
                } else {
                    glyph = cyclingGlyph;
                }
                color = 0xffbfbfbf;
            }

            FormattedCharSequence c = FormattedCharSequence.codepoint(glyph, style);
            graphics.drawString(font, c, x[0] + (glyphWidth - font.width(c)) / 2, y, color, false);
            x[0] += glyphWidth;
            return true;
        });
    }

    private static int getMaxTicks(int glyph) {
        return (int) (getCyclingOptions(glyph).length * 1.75f);
    }

    private static String[] getCyclingOptions(int glyph) {
        return FlapDisplaySection.getFlapCycle(Character.isDigit(glyph) ? "numeric" : "alphabet");
    }
}
