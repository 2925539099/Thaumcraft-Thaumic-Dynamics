package com.mysterydynamics.compat;

import com.mysterydynamics.ModItems;
import net.minecraft.world.item.ItemStack;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.research.ResearchBookApi;

import java.util.ArrayList;
import java.util.List;

/**
 * Thaumonomicon 多方块结构页：机械注魔祭坛（3×3×3）。
 *
 * <p>结构本身沿用原版祭坛的排布，只是把两种材料换成本模组的构材：</p>
 * <ul>
 *   <li>底层四角：奥法机械构材，底层中心：奥术基座</li>
 *   <li>第二层四角：未调配源质分流端</li>
 *   <li>顶层中心：矩阵枢纽</li>
 * </ul>
 *
 * <p>研究书的多方块页从<b>上往下</b>渲染，所以方块列表按「顶层 → 中层 → 底层」顺序排列。</p>
 */
public final class MechanicalPillarConstruct {

    private static final int SIZE = 3;

    private MechanicalPillarConstruct() {
    }

    public static ResearchBookApi.Construct create() {
        ItemStack hub = new ItemStack(ModItems.MATRIX_HUB_ITEM.get());
        ItemStack splitter = new ItemStack(ModItems.UNTUNED_ESSENTIA_SPLITTER_ITEM.get());
        ItemStack construct = new ItemStack(ModItems.ARCANE_MECHANICAL_CONSTRUCT_ITEM.get());
        ItemStack pedestal = ThaumcraftItems.pedestal();

        List<ItemStack> blocks = new ArrayList<>(SIZE * SIZE * SIZE);
        // 顶层（y=2）：中心为矩阵枢纽
        for (int i = 0; i < SIZE * SIZE; i++) {
            blocks.add(i == 4 ? hub : ItemStack.EMPTY);
        }
        // 第二层（y=1）：四角为未调配源质分流端
        for (int i = 0; i < SIZE * SIZE; i++) {
            blocks.add(isCorner(i) ? splitter : ItemStack.EMPTY);
        }
        // 底层（y=0）：四角为奥法机械构材，中心为奥术基座
        for (int i = 0; i < SIZE * SIZE; i++) {
            blocks.add(i == 4 ? pedestal : (isCorner(i) ? construct : ItemStack.EMPTY));
        }

        AspectList cost = new AspectList()
                .add(Aspect.AIR, 50)
                .add(Aspect.FIRE, 50)
                .add(Aspect.WATER, 50)
                .add(Aspect.EARTH, 50)
                .add(Aspect.ORDER, 50)
                .add(Aspect.ENTROPY, 50);
        return new ResearchBookApi.Construct(cost, List.copyOf(blocks), SIZE, SIZE, SIZE);
    }

    /** 3×3 网格里四角的序号（0,2,6,8）。 */
    private static boolean isCorner(int index) {
        int x = index % SIZE;
        int z = index / SIZE;
        return x != 1 && z != 1;
    }
}
