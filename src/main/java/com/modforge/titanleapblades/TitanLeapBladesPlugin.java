package com.modforge.titanleapblades;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;

public final class TitanLeapBladesPlugin extends JavaPlugin implements Listener, CommandExecutor {
    private static final long LEAP_COOLDOWN_MS = 4_000;
    private static final long SLAM_WINDOW_MS = 2_800;
    private static final double SLAM_RADIUS = 4.5;
    private static final double SLAM_DAMAGE = 9.0;

    private NamespacedKey bladeKey;
    private NamespacedKey recipeKey;
    private final Map<UUID, Long> leapCooldowns = new HashMap<>();
    private final Map<UUID, Long> slamReadyUntil = new HashMap<>();

    @Override
    public void onEnable() {
        bladeKey = new NamespacedKey(this, "titan_leap_blade");
        recipeKey = new NamespacedKey(this, "titan_leap_blades_recipe");

        Bukkit.getPluginManager().registerEvents(this, this);
        registerRecipe();

        if (getCommand("titanblades") != null) {
            getCommand("titanblades").setExecutor(this);
        }
    }

    @Override
    public void onDisable() {
        leapCooldowns.clear();
        slamReadyUntil.clear();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can receive Titan Leap Blades.");
            return true;
        }

        player.getInventory().addItem(createBlade());
        player.getInventory().addItem(createBlade());
        player.sendMessage(ChatColor.GREEN + "Titan Leap Blades added to your inventory.");
        return true;
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }

        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        Player player = event.getPlayer();
        if (!isTitanBlade(player.getInventory().getItemInMainHand())) {
            return;
        }

        event.setCancelled(true);
        long now = System.currentTimeMillis();
        long lastLeap = leapCooldowns.getOrDefault(player.getUniqueId(), 0L);
        long remaining = LEAP_COOLDOWN_MS - (now - lastLeap);

        if (remaining > 0) {
            player.sendActionBar(ChatColor.RED + "Leap recharging: " + String.format("%.1f", remaining / 1000.0) + "s");
            return;
        }

        leapCooldowns.put(player.getUniqueId(), now);
        slamReadyUntil.put(player.getUniqueId(), now + SLAM_WINDOW_MS);

        Vector direction = player.getLocation().getDirection().normalize();
        Vector velocity = direction.multiply(1.65).setY(0.85);
        player.setVelocity(velocity);

        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_BREEZE_JUMP, 1.0f, 0.85f);
        player.getWorld().spawnParticle(Particle.CLOUD, player.getLocation().add(0, 0.25, 0), 28, 0.35, 0.12, 0.35, 0.035);
        player.sendActionBar(ChatColor.AQUA + "Titan Leap primed. Land hard to smash.");
    }

    @EventHandler
    public void onFallDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }

        if (event.getCause() != EntityDamageEvent.DamageCause.FALL) {
            return;
        }

        Long readyUntil = slamReadyUntil.remove(player.getUniqueId());
        if (readyUntil == null || readyUntil < System.currentTimeMillis()) {
            return;
        }

        event.setCancelled(true);
        smash(player);
    }

    private void smash(Player player) {
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_GENERIC_EXPLODE, 0.85f, 0.65f);
        player.getWorld().spawnParticle(Particle.EXPLOSION, player.getLocation(), 2, 0.2, 0.1, 0.2, 0);
        player.getWorld().spawnParticle(Particle.CRIT, player.getLocation().add(0, 0.15, 0), 80, SLAM_RADIUS / 2, 0.25, SLAM_RADIUS / 2, 0.2);

        for (Entity nearby : player.getNearbyEntities(SLAM_RADIUS, SLAM_RADIUS, SLAM_RADIUS)) {
            if (!(nearby instanceof LivingEntity target) || target.equals(player)) {
                continue;
            }

            double distance = Math.max(1.0, target.getLocation().distance(player.getLocation()));
            double damage = Math.max(4.0, SLAM_DAMAGE - distance);
            target.damage(damage, player);

            Vector knockback = target.getLocation().toVector().subtract(player.getLocation().toVector()).normalize();
            knockback.multiply(1.05).setY(0.45);
            target.setVelocity(knockback);
        }
    }

    private void registerRecipe() {
        ItemStack result = createBlade();
        result.setAmount(2);

        ShapedRecipe recipe = new ShapedRecipe(recipeKey, result);
        recipe.shape("EDE", "INI", " S ");
        recipe.setIngredient('E', Material.ENDER_PEARL);
        recipe.setIngredient('D', Material.DIAMOND);
        recipe.setIngredient('I', Material.IRON_INGOT);
        recipe.setIngredient('N', Material.NETHERITE_SCRAP);
        recipe.setIngredient('S', Material.STICK);
        Bukkit.addRecipe(recipe);
    }

    private ItemStack createBlade() {
        ItemStack item = new ItemStack(Material.NETHERITE_SWORD);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(ChatColor.AQUA + "" + ChatColor.BOLD + "Titan Leap Blade");
        meta.setLore(java.util.List.of(
                ChatColor.GRAY + "Right-click to leap forward.",
                ChatColor.GRAY + "Land after leaping to trigger a smash shockwave.",
                ChatColor.DARK_GRAY + "Craftable ModForge weapon"));
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        meta.getPersistentDataContainer().set(bladeKey, PersistentDataType.BYTE, (byte) 1);

        item.setItemMeta(meta);
        return item;
    }

    private boolean isTitanBlade(ItemStack item) {
        if (item == null || item.getType() != Material.NETHERITE_SWORD || !item.hasItemMeta()) {
            return false;
        }

        Byte marker = item.getItemMeta().getPersistentDataContainer().get(bladeKey, PersistentDataType.BYTE);
        return marker != null && marker == (byte) 1;
    }
}
