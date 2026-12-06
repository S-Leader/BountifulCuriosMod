package keletu.bountifulcurios.item;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ToolAction;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

public class BaubleShieldItem extends ShieldItem implements IImmuneBauble {
    private final Item repairItem;
    private final Set<MobEffect> immunities = new HashSet<>();
    private final List<AttributeEntry> attributes = new ArrayList<>();

    public BaubleShieldItem(Properties properties, Item repairItem) {
        super(properties);
        this.repairItem = repairItem;
    }

    @Override
    public Set<MobEffect> getImmunities() {
        return immunities;
    }

    @Override
    public List<AttributeEntry> getBaubleAttributes() {
        return attributes;
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
        Multimap<Attribute, AttributeModifier> result = HashMultimap.create();

        if (slot == EquipmentSlot.MAINHAND || slot == EquipmentSlot.OFFHAND) {
            for (AttributeEntry entry : getBaubleAttributes()) {
                result.put(entry.attribute(), new AttributeModifier(entry.id(), entry.name(), entry.amount(), entry.operation()));
            }
        }

        return result;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        super.inventoryTick(stack, level, entity, slotId, isSelected);

        if (!level.isClientSide && entity instanceof LivingEntity player) {
            if (player.getMainHandItem() == stack || player.getOffhandItem() == stack) {
                getImmunities().forEach(player::removeEffect);
            }
        }
    }

    /**
     * A bauble shield is "broken" once it is down to its last point of durability, the same way an elytra is.
     * It never actually breaks: it just stops working as a shield until it is repaired.
     */
    public static boolean isBroken(ItemStack stack) {
        return stack.isDamageableItem() && stack.getDamageValue() >= stack.getMaxDamage() - 1;
    }

    // Every durability loss (vanilla shield blocking, combat mods, thorns, ...) goes through ItemStack.hurtAndBreak,
    // which asks the item how much damage to really apply. Capping it here keeps the shield at 1 durability
    // instead of letting it break and disappear.
    @Override
    public <T extends LivingEntity> int damageItem(ItemStack stack, int amount, T entity, Consumer<T> onBroken) {
        int left = stack.getMaxDamage() - 1 - stack.getDamageValue();
        return Math.max(0, Math.min(amount, left));
    }

    // A broken shield can't be raised.
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (isBroken(stack)) {
            return InteractionResultHolder.fail(stack);
        }
        return super.use(level, player, hand);
    }

    // LivingEntity.isBlocking checks this, so a broken shield stops blocking even if it is still held up.
    @Override
    public boolean canPerformAction(ItemStack stack, ToolAction toolAction) {
        return !isBroken(stack) && super.canPerformAction(stack, toolAction);
    }

    // If the shield breaks while it is raised, lower it.
    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remainingUseDuration) {
        if (isBroken(stack)) {
            entity.stopUsingItem();
            return;
        }
        super.onUseTick(level, entity, stack, remainingUseDuration);
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repairCandidate) {
        return repairCandidate.is(repairItem) || super.isValidRepairItem(stack, repairCandidate);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId(stack) + ".tooltip.0").withStyle(ChatFormatting.BLUE));
        if (isBroken(stack)) {
            tooltip.add(Component.translatable("item.bountifulcurios.bauble_shield.broken").withStyle(ChatFormatting.RED));
        }
    }
}
