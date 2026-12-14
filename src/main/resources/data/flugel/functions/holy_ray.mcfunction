tag @s add flugel_caster
scoreboard players set #r flugel 0
scoreboard players set #8 flugel 8
playsound minecraft:entity.warden.sonic_boom player @a ~ ~ ~ 1.5 1.6
playsound minecraft:block.beacon.power_select player @a ~ ~ ~ 1.5 2
playsound minecraft:entity.firework_rocket.blast player @a ~ ~ ~ 1.5 0.8
execute anchored eyes positioned ^ ^-0.2 ^0.6 run particle minecraft:flash ~ ~ ~ 0 0 0 0 1 force
execute anchored eyes positioned ^ ^-0.2 ^0.8 run particle minecraft:end_rod ~ ~ ~ 0.25 0.25 0.25 0.12 25 force
execute anchored eyes positioned ^ ^-0.2 ^0.8 run particle minecraft:dust 1 0.45 0.8 1.6 ~ ~ ~ 0.3 0.3 0.3 0 25 force
execute anchored eyes positioned ^ ^-0.2 ^1 run function flugel:ray
tag @e[tag=flugel_hit] remove flugel_hit
tag @s remove flugel_caster
