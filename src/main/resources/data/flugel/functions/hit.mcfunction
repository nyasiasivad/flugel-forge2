tag @s add flugel_hit
damage @s 10 minecraft:magic by @a[tag=flugel_caster,limit=1]
execute at @s run particle minecraft:end_rod ~ ~1 ~ 0.3 0.5 0.3 0.2 40 force
execute at @s run particle minecraft:dust 1 0.45 0.8 2 ~ ~1 ~ 0.4 0.6 0.4 0 40 force
execute at @s run particle minecraft:flash ~ ~1 ~ 0 0 0 0 1 force
execute at @s run playsound minecraft:entity.firework_rocket.twinkle player @a ~ ~ ~ 1 1
