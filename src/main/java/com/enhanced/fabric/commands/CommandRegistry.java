package com.enhanced.fabric.commands;

import com.enhanced.fabric.EnhancedFabricMod;
import com.enhanced.fabric.config.ModConfig;
import com.enhanced.fabric.util.PermissionUtil;
import com.enhanced.fabric.util.TextUtil;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.command.CommandSource;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.util.Collection;
import java.util.List;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

/**
 * Registers all plugin commands based on configuration.
 */
public class CommandRegistry {

    public static void registerAll(EnhancedFabricMod mod) {
        ModConfig config = mod.getConfigManager().getConfig();

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            // Reload command
            dispatcher.register(literal("efreload")
                    .requires(source -> {
                        if (source.getEntity() instanceof ServerPlayerEntity player) {
                            return PermissionUtil.hasPermission(player, "enhancedfabric.admin.reload");
                        }
                        return source.hasPermissionLevel(4);
                    })
                    .executes(context -> {
                        mod.getConfigManager().reloadConfig();
                        context.getSource().sendFeedback(
                                () -> TextUtil.colorize("&aConfiguration reloaded successfully!"),
                                true
                        );
                        return 1;
                    })
            );

            // Home commands
            if (config.teleport.enabled) {
                registerHomeCommands(dispatcher, mod, config);
            }

            // Economy commands
            if (config.economy.enabled) {
                registerEconomyCommands(dispatcher, mod, config);
            }

            // Utility commands
            if (config.utility.enabled) {
                registerUtilityCommands(dispatcher, mod, config);
            }

            // Moderation commands
            if (config.moderation.enabled) {
                registerModerationCommands(dispatcher, mod, config);
            }

            // GUI Menu commands
            if (config.guiMenu.enabled) {
                registerMenuCommands(dispatcher, mod, config);
            }
        });
    }

    private static void registerHomeCommands(var dispatcher, EnhancedFabricMod mod, ModConfig config) {
        // /sethome <name>
        if (config.teleport.setHomeCommand) {
            dispatcher.register(literal("sethome")
                    .requires(source -> source.isExecutedByPlayer())
                    .then(argument("name", StringArgumentType.word())
                            .executes(context -> {
                                ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
                                String name = StringArgumentType.getString(context, "name");

                                if (!PermissionUtil.hasPermission(player, "enhancedfabric.home.set")) {
                                    player.sendMessage(TextUtil.colorize("&cYou don't have permission!"), false);
                                    return 0;
                                }

                                if (mod.getTeleportManager().setHome(player, name)) {
                                    player.sendMessage(TextUtil.colorize("&aHome '" + name + "' set!"), false);
                                    return 1;
                                } else {
                                    player.sendMessage(TextUtil.colorize("&cMax homes reached or error occurred!"), false);
                                    return 0;
                                }
                            })
                    )
            );
        }

        // /home <name>
        if (config.teleport.homeCommand) {
            dispatcher.register(literal("home")
                    .requires(source -> source.isExecutedByPlayer())
                    .then(argument("name", StringArgumentType.word())
                            .suggests((context, builder) -> {
                                ServerPlayerEntity player = context.getSource().getPlayer();
                                if (player != null) {
                                    List<String> homes = mod.getTeleportManager().getHomes(player.getUuid());
                                    return CommandSource.suggestMatching(homes, builder);
                                }
                                return builder.buildFuture();
                            })
                            .executes(context -> {
                                ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
                                String name = StringArgumentType.getString(context, "name");

                                if (!PermissionUtil.hasPermission(player, "enhancedfabric.home.use")) {
                                    player.sendMessage(TextUtil.colorize("&cYou don't have permission!"), false);
                                    return 0;
                                }

                                if (mod.getTeleportManager().teleportHome(player, name, context.getSource().getServer())) {
                                    player.sendMessage(TextUtil.colorize("&aTeleported to home '" + name + "'!"), false);
                                    return 1;
                                } else {
                                    player.sendMessage(TextUtil.colorize("&cHome not found or on cooldown!"), false);
                                    return 0;
                                }
                            })
                    )
            );
        }

        // /delhome <name>
        dispatcher.register(literal("delhome")
                .requires(source -> source.isExecutedByPlayer())
                .then(argument("name", StringArgumentType.word())
                        .suggests((context, builder) -> {
                            ServerPlayerEntity player = context.getSource().getPlayer();
                            if (player != null) {
                                List<String> homes = mod.getTeleportManager().getHomes(player.getUuid());
                                return CommandSource.suggestMatching(homes, builder);
                            }
                            return builder.buildFuture();
                        })
                        .executes(context -> {
                            ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
                            String name = StringArgumentType.getString(context, "name");

                            if (mod.getTeleportManager().deleteHome(player, name)) {
                                player.sendMessage(TextUtil.colorize("&aHome '" + name + "' deleted!"), false);
                                return 1;
                            } else {
                                player.sendMessage(TextUtil.colorize("&cFailed to delete home!"), false);
                                return 0;
                            }
                        })
                )
        );

        // /homes
        dispatcher.register(literal("homes")
                .requires(source -> source.isExecutedByPlayer())
                .executes(context -> {
                    ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
                    List<String> homes = mod.getTeleportManager().getHomes(player.getUuid());

                    if (homes.isEmpty()) {
                        player.sendMessage(TextUtil.colorize("&eYou don't have any homes set!"), false);
                    } else {
                        player.sendMessage(TextUtil.colorize("&aYour homes: &f" + String.join(", ", homes)), false);
                    }
                    return 1;
                })
        );

        // /spawn
        if (config.teleport.spawnCommand) {
            dispatcher.register(literal("spawn")
                    .requires(source -> source.isExecutedByPlayer())
                    .executes(context -> {
                        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();

                        if (!PermissionUtil.hasPermission(player, "enhancedfabric.spawn")) {
                            player.sendMessage(TextUtil.colorize("&cYou don't have permission!"), false);
                            return 0;
                        }

                        mod.getTeleportManager().teleportSpawn(player, context.getSource().getServer());
                        player.sendMessage(TextUtil.colorize("&aTeleported to spawn!"), false);
                        return 1;
                    })
            );
        }

        // /back
        if (config.teleport.backCommand) {
            dispatcher.register(literal("back")
                    .requires(source -> source.isExecutedByPlayer())
                    .executes(context -> {
                        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();

                        if (!PermissionUtil.hasPermission(player, "enhancedfabric.back")) {
                            player.sendMessage(TextUtil.colorize("&cYou don't have permission!"), false);
                            return 0;
                        }

                        if (mod.getTeleportManager().teleportBack(player, context.getSource().getServer())) {
                            player.sendMessage(TextUtil.colorize("&aTeleported to previous location!"), false);
                            return 1;
                        } else {
                            player.sendMessage(TextUtil.colorize("&cNo previous location found!"), false);
                            return 0;
                        }
                    })
            );
        }
    }

    private static void registerEconomyCommands(var dispatcher, EnhancedFabricMod mod, ModConfig config) {
        // /balance [player]
        if (config.economy.balanceCommand) {
            dispatcher.register(literal("balance")
                    .requires(source -> source.isExecutedByPlayer())
                    .executes(context -> {
                        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
                        double balance = mod.getEconomyManager().getBalance(player.getUuid());
                        player.sendMessage(TextUtil.colorize(
                                "&aYour balance: &f" + mod.getEconomyManager().formatBalance(balance)
                        ), false);
                        return 1;
                    })
                    .then(argument("player", EntityArgumentType.player())
                            .requires(source -> {
                                if (source.getEntity() instanceof ServerPlayerEntity player) {
                                    return PermissionUtil.hasPermission(player, "enhancedfabric.balance.others");
                                }
                                return source.hasPermissionLevel(2);
                            })
                            .executes(context -> {
                                ServerPlayerEntity target = EntityArgumentType.getPlayer(context, "player");
                                double balance = mod.getEconomyManager().getBalance(target.getUuid());
                                context.getSource().sendFeedback(
                                        () -> TextUtil.colorize("&e" + target.getName().getString() +
                                                "'s balance: &f" + mod.getEconomyManager().formatBalance(balance)),
                                        false
                                );
                                return 1;
                            })
                    )
            );

            // Alias
            dispatcher.register(literal("bal").redirect(dispatcher.findNode(List.of("balance"))));
        }

        // /pay <player> <amount>
        if (config.economy.payCommand) {
            dispatcher.register(literal("pay")
                    .requires(source -> source.isExecutedByPlayer())
                    .then(argument("player", EntityArgumentType.player())
                            .then(argument("amount", DoubleArgumentType.doubleArg(0.01))
                                    .executes(context -> {
                                        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
                                        ServerPlayerEntity target = EntityArgumentType.getPlayer(context, "player");
                                        double amount = DoubleArgumentType.getDouble(context, "amount");

                                        if (!PermissionUtil.hasPermission(player, "enhancedfabric.pay")) {
                                            player.sendMessage(TextUtil.colorize("&cYou don't have permission!"), false);
                                            return 0;
                                        }

                                        if (player.getUuid().equals(target.getUuid())) {
                                            player.sendMessage(TextUtil.colorize("&cYou cannot pay yourself!"), false);
                                            return 0;
                                        }

                                        if (mod.getEconomyManager().transfer(player.getUuid(), target.getUuid(), amount)) {
                                            String formatted = mod.getEconomyManager().formatBalance(amount);
                                            player.sendMessage(TextUtil.colorize(
                                                    "&aYou sent &f" + formatted + "&a to &f" + target.getName().getString()
                                            ), false);
                                            target.sendMessage(TextUtil.colorize(
                                                    "&aYou received &f" + formatted + "&a from &f" + player.getName().getString()
                                            ), false);
                                            return 1;
                                        } else {
                                            player.sendMessage(TextUtil.colorize("&cInsufficient funds!"), false);
                                            return 0;
                                        }
                                    })
                            )
                    )
            );
        }

        // /baltop
        if (config.economy.baltopCommand) {
            dispatcher.register(literal("baltop")
                    .executes(context -> {
                        var topBalances = mod.getEconomyManager().getTopBalances(10);

                        context.getSource().sendFeedback(
                                () -> TextUtil.colorize("&6&l=== Top Balances ==="),
                                false
                        );

                        for (int i = 0; i < topBalances.size(); i++) {
                            var entry = topBalances.get(i);
                            int rank = i + 1;
                            String formatted = mod.getEconomyManager().formatBalance(entry.balance);

                            context.getSource().sendFeedback(
                                    () -> TextUtil.colorize("&e" + rank + ". &f" + entry.username + " &7- &a" + formatted),
                                    false
                            );
                        }

                        return 1;
                    })
            );
        }
    }

    private static void registerUtilityCommands(var dispatcher, EnhancedFabricMod mod, ModConfig config) {
        // /heal [player]
        if (config.utility.healCommand) {
            dispatcher.register(literal("heal")
                    .requires(source -> source.isExecutedByPlayer())
                    .executes(context -> {
                        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();

                        if (!PermissionUtil.hasPermission(player, "enhancedfabric.heal")) {
                            player.sendMessage(TextUtil.colorize("&cYou don't have permission!"), false);
                            return 0;
                        }

                        player.setHealth(player.getMaxHealth());
                        player.getHungerManager().setFoodLevel(20);
                        player.sendMessage(TextUtil.colorize("&aYou have been healed!"), false);
                        return 1;
                    })
                    .then(argument("player", EntityArgumentType.player())
                            .requires(source -> {
                                if (source.getEntity() instanceof ServerPlayerEntity player) {
                                    return PermissionUtil.hasPermission(player, "enhancedfabric.heal.others");
                                }
                                return source.hasPermissionLevel(2);
                            })
                            .executes(context -> {
                                ServerPlayerEntity target = EntityArgumentType.getPlayer(context, "player");
                                target.setHealth(target.getMaxHealth());
                                target.getHungerManager().setFoodLevel(20);

                                target.sendMessage(TextUtil.colorize("&aYou have been healed!"), false);
                                context.getSource().sendFeedback(
                                        () -> TextUtil.colorize("&aHealed " + target.getName().getString()),
                                        true
                                );
                                return 1;
                            })
                    )
            );
        }

        // /feed [player]
        if (config.utility.feedCommand) {
            dispatcher.register(literal("feed")
                    .requires(source -> source.isExecutedByPlayer())
                    .executes(context -> {
                        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();

                        if (!PermissionUtil.hasPermission(player, "enhancedfabric.feed")) {
                            player.sendMessage(TextUtil.colorize("&cYou don't have permission!"), false);
                            return 0;
                        }

                        player.getHungerManager().setFoodLevel(20);
                        player.getHungerManager().setSaturationLevel(20.0f);
                        player.sendMessage(TextUtil.colorize("&aYou have been fed!"), false);
                        return 1;
                    })
            );
        }
    }

    private static void registerModerationCommands(var dispatcher, EnhancedFabricMod mod, ModConfig config) {
        // /kick <player> [reason]
        if (config.moderation.kickCommand) {
            dispatcher.register(literal("kick")
                    .requires(source -> {
                        if (source.getEntity() instanceof ServerPlayerEntity player) {
                            return PermissionUtil.hasPermission(player, "enhancedfabric.mod.kick");
                        }
                        return source.hasPermissionLevel(3);
                    })
                    .then(argument("player", EntityArgumentType.player())
                            .executes(context -> {
                                ServerPlayerEntity target = EntityArgumentType.getPlayer(context, "player");
                                target.networkHandler.disconnect(Text.literal("Kicked from the server"));
                                context.getSource().sendFeedback(
                                        () -> TextUtil.colorize("&aKicked " + target.getName().getString()),
                                        true
                                );
                                return 1;
                            })
                            .then(argument("reason", StringArgumentType.greedyString())
                                    .executes(context -> {
                                        ServerPlayerEntity target = EntityArgumentType.getPlayer(context, "player");
                                        String reason = StringArgumentType.getString(context, "reason");
                                        target.networkHandler.disconnect(Text.literal("Kicked: " + reason));
                                        context.getSource().sendFeedback(
                                                () -> TextUtil.colorize("&aKicked " + target.getName().getString() + " for: " + reason),
                                                true
                                        );
                                        return 1;
                                    })
                            )
                    )
            );
        }
    }

    private static void registerMenuCommands(var dispatcher, EnhancedFabricMod mod, ModConfig config) {
        // /menu [menuId]
        dispatcher.register(literal("menu")
                .requires(source -> source.isExecutedByPlayer())
                .executes(context -> {
                    ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
                    // Open default main menu
                    if (mod.getMenuManager() != null) {
                        mod.getMenuManager().openMenu(player, "main");
                        return 1;
                    }
                    return 0;
                })
                .then(argument("menuId", StringArgumentType.word())
                        .suggests((context, builder) -> {
                            if (mod.getMenuManager() != null) {
                                return CommandSource.suggestMatching(
                                        mod.getMenuManager().getMenus().keySet(),
                                        builder
                                );
                            }
                            return builder.buildFuture();
                        })
                        .executes(context -> {
                            ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
                            String menuId = StringArgumentType.getString(context, "menuId");

                            if (mod.getMenuManager() != null) {
                                mod.getMenuManager().openMenu(player, menuId);
                                return 1;
                            }
                            return 0;
                        })
                )
        );

        // /menureload - Reload menu configurations
        dispatcher.register(literal("menureload")
                .requires(source -> {
                    if (source.getEntity() instanceof ServerPlayerEntity player) {
                        return PermissionUtil.hasPermission(player, "enhancedfabric.admin.menureload");
                    }
                    return source.hasPermissionLevel(4);
                })
                .executes(context -> {
                    if (mod.getMenuManager() != null) {
                        mod.getMenuManager().reloadMenus();
                        context.getSource().sendFeedback(
                                () -> TextUtil.colorize("&aMenu configurations reloaded successfully!"),
                                true
                        );
                        return 1;
                    }
                    return 0;
                })
        );
    }
}
