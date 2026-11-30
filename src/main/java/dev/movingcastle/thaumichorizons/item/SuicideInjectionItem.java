package dev.movingcastle.thaumichorizons.item;

import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * The Suicide Injection (original {@code ItemSuicidePill}, "for testing purposes only"; user S2 a, 2026-11-30). Right-click: 1000 damage of
 * the {@code thaumichorizons:suicide} type (tagged bypasses_armor, as the original's setDamageBypassesArmor). The stack is kept.
 */
public class SuicideInjectionItem extends Item {
    public static final ResourceKey<DamageType> SUICIDE = ResourceKey.create(Registries.DAMAGE_TYPE,
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(ThaumicHorizons.MODID, "suicide"));
    public static final float DAMAGE = 1000.0F;

    public SuicideInjectionItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide()) {
            player.hurt(new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(SUICIDE)), DAMAGE);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.thaumichorizons.suicide_injection.tooltip.1"));
        tooltip.add(Component.translatable("item.thaumichorizons.suicide_injection.tooltip.2"));
    }
}
