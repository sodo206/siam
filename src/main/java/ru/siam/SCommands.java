package ru.siam;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

public final class SCommands {
   private static String lang(CommandSourceStack s) {
      ServerPlayer p = s.getPlayer();
      return p != null ? I18n.lang(p) : I18n.RU;
   }

   static void ok(CommandSourceStack s, String ru, String en, Object... args) {
      String l = lang(s);
      okText(s, I18n.s(l, ru, en, args));
   }

   static void okText(CommandSourceStack s, String t) {
      String l = lang(s);
      s.sendSuccess(() -> Component.literal(I18n.pick(l, "§d[Сиам] §f", "§d[Siam] §f") + t), true);
   }

   public static void init() {
      CommandRegistrationCallback.EVENT
         .register(
            (CommandRegistrationCallback)(dispatcher, registry, env) -> {
               LiteralArgumentBuilder<CommandSourceStack> root = (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)Commands.literal("siam")
                     .requires(s -> s.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)))
                  .executes(
                     c -> {
                        CommandSourceStack src = (CommandSourceStack)c.getSource();
                        String l = lang(src);
                        Link link = Siam.current();
                        String t;
                        if (link == null) {
                           t = I18n.pick(l, "связи нет", "no link");
                        } else {
                           t = I18n.pick(l, "связь: ", "link: ")
                              + link.name(l)
                              + " ("
                              + link.id
                              + ")"
                              + I18n.pick(l, ", осталось ", ", left ")
                              + Siam.state.ticksLeft / 20
                              + I18n.pick(l, " с", " s")
                              + (Siam.state.paused ? I18n.pick(l, ", пауза", ", paused") : "");
                        }

                        t = t
                           + "\n§7"
                           + I18n.pick(l, "Круг ", "Round ")
                           + Siam.state.round
                           + I18n.pick(l, ": прошло ", ": done ")
                           + Siam.state.done.size()
                           + I18n.pick(l, " из ", " of ")
                           + Links.ALL.size();
                        okText(src, t);
                        return 1;
                     }
                  );
               root.then(Commands.literal("next").executes(c -> {
                  Siam.begin(Siam.pickNext());
                  return 1;
               }));
               root.then(
                  Commands.literal("link")
                     .then(
                        Commands.argument("id", StringArgumentType.word())
                           .suggests((c, b) -> SharedSuggestionProvider.suggest(Links.ALL.keySet(), b))
                           .executes(c -> {
                              String id = StringArgumentType.getString(c, "id");
                              Link l = Links.ALL.get(id);
                              if (l == null) {
                                 CommandSourceStack src = (CommandSourceStack)c.getSource();
                                 src.sendFailure(
                                    Component.literal(I18n.s(lang(src), "Нет такой связи: %s", "No such link: %s", id))
                                 );
                                 return 0;
                              } else {
                                 Siam.begin(l);
                                 return 1;
                              }
                           })
                     )
               );
               root.then(Commands.literal("swap").executes(c -> {
                  Siam.swap();
                  ok((CommandSourceStack)c.getSource(), "роли поменялись", "roles swapped");
                  return 1;
               }));
               root.then(Commands.literal("pause").executes(c -> {
                  Siam.state.paused = true;
                  Siam.state.save();
                  ok(
                     (CommandSourceStack)c.getSource(),
                     "таймер на паузе (связь продолжает действовать)",
                     "timer paused (the link still works)"
                  );
                  return 1;
               }));
               root.then(Commands.literal("resume").executes(c -> {
                  Siam.state.paused = false;
                  Siam.state.save();
                  ok((CommandSourceStack)c.getSource(), "таймер идёт", "timer running");
                  return 1;
               }));
               root.then(Commands.literal("stop").executes(c -> {
                  Siam.state.paused = true;
                  Siam.begin(null);
                  ok(
                     (CommandSourceStack)c.getSource(),
                     "связь снята, таймер на паузе. /siam next — продолжить",
                     "link removed, timer paused. /siam next — continue"
                  );
                  return 1;
               }));
               root.then(Commands.literal("time").then(Commands.argument("sec", IntegerArgumentType.integer(5, 3600)).executes(c -> {
                  Siam.state.ticksLeft = IntegerArgumentType.getInteger(c, "sec") * 20;
                  ok((CommandSourceStack)c.getSource(), "до смены %d с", "next change in %d s", Siam.state.ticksLeft / 20);
                  return 1;
               })));
               root.then(
                  Commands.literal("list")
                     .executes(
                        c -> {
                           CommandSourceStack src = (CommandSourceStack)c.getSource();
                           String l = lang(src);
                           StringBuilder sb = new StringBuilder();

                           for (Link link : Links.ALL.values()) {
                              sb.append("\n§e")
                                 .append(link.id)
                                 .append(" §7— §f")
                                 .append(link.name(l))
                                 .append(link.roles ? I18n.pick(l, " §c(роли)", " §c(roles)") : I18n.pick(l, " §a(общая)", " §a(shared)"))
                                 .append(Siam.config.disabled.contains(link.id) ? I18n.pick(l, " §8выкл", " §8off") : "");
                           }

                           ok(src, "связи: %s", "links: %s", sb.toString());
                           return 1;
                        }
                     )
               );
               root.then(Commands.literal("rules").executes(c -> {
                  Siam.tellRules(((CommandSourceStack)c.getSource()).getPlayerOrException());
                  return 1;
               }));
               root.then(
                  ((LiteralArgumentBuilder)Commands.literal("dummy")
                        .executes(
                           c -> {
                              ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                              LivingEntity old = Siam.living(Siam.dummy);
                              if (old != null) {
                                 U.tp(old, p.getX() + p.getLookAngle().x * 4.0, p.getY(), p.getZ() + p.getLookAngle().z * 4.0);
                                 ok((CommandSourceStack)c.getSource(), "двойник перенесён к тебе", "the dummy was moved to you");
                                 return 1;
                              }

                              String name = p.getGameProfile().name().equalsIgnoreCase("NorthKenza") ? "xleafxup" : "NorthKenza";
                              double x = p.getX() + p.getLookAngle().x * 4.0;
                              double z = p.getZ() + p.getLookAngle().z * 4.0;
                              Siam.cmd(
                                 "summon minecraft:mannequin "
                                    + x
                                    + " "
                                    + p.getY()
                                    + " "
                                    + z
                                    + " {profile:{name:\""
                                    + name
                                    + "\"},CustomName:\""
                                    + name
                                    + "\",CustomNameVisible:1b,Tags:[\"siam_dummy\"]}"
                              );

                              for (Entity e : p.level().getEntities(p, p.getBoundingBox().inflate(10.0), ex -> ex.entityTags().contains("siam_dummy"))) {
                                 Siam.dummy = e.getUUID();
                                 Siam.state.dummy = e.getStringUUID();
                                 Siam.state.save();
                              }

                              ok(
                                 (CommandSourceStack)c.getSource(),
                                 "двойник %s создан. Пока ты один на сервере, он твой близнец. /siam act — его ход, /siam swap — поменяться ролями, /siam dummy remove — убрать",
                                 "dummy %s created. While you are alone on the server, they are your twin. /siam act — their move, /siam swap — swap roles, /siam dummy remove — remove",
                                 name
                              );
                              return 1;
                           }
                        ))
                     .then(Commands.literal("remove").executes(c -> {
                        LivingEntity d = Siam.living(Siam.dummy);
                        if (d != null) {
                           d.discard();
                        }

                        Siam.dummy = null;
                        Siam.state.dummy = null;
                        Siam.state.save();
                        ok((CommandSourceStack)c.getSource(), "двойник убран", "dummy removed");
                        return 1;
                     }))
               );
               root.then(
                  ((LiteralArgumentBuilder)Commands.literal("act").executes(c -> {
                        okText((CommandSourceStack)c.getSource(), Acts.run("link", lang((CommandSourceStack)c.getSource())));
                        return 1;
                     }))
                     .then(
                        Commands.argument("what", StringArgumentType.word())
                           .suggests(
                              (c, b) -> SharedSuggestionProvider.suggest(
                                 List.of("link", "fire", "water", "milk", "shears", "upgrader", "armor", "leaves", "kill", "feed"), b
                              )
                           )
                           .executes(c -> {
                              okText(
                                 (CommandSourceStack)c.getSource(),
                                 Acts.run(StringArgumentType.getString(c, "what"), lang((CommandSourceStack)c.getSource()))
                              );
                              return 1;
                           })
                     )
               );
               dispatcher.register(root);
            }
         );
   }

   private SCommands() {
   }
}
