scoreboard players add #r flugel 1
particle minecraft:end_rod ~ ~ ~ 0 0 0 0 1 force
particle minecraft:dust 1 0.45 0.8 1.3 ~ ~ ~ 0.08 0.08 0.08 0 2 force
particle minecraft:dust 1 1 1 0.7 ~ ~ ~ 0.03 0.03 0.03 0 1 force
scoreboard players operation #p flugel = #r flugel
scoreboard players operation #p flugel %= #8 flugel
function flugel:helix
execute as @e[distance=..1.5,tag=!flugel_caster,tag=!flugel_hit,type=!minecraft:item,type=!minecraft:experience_orb,type=!minecraft:marker,type=!minecraft:armor_stand] run function flugel:hit
execute if block ~ ~ ~ #flugel:passable if score #r flugel matches ..80 positioned ^ ^ ^0.5 run function flugel:ray
execute unless block ~ ~ ~ #flugel:passable positioned ^ ^ ^-0.6 run function flugel:ray_end
execute if score #r flugel matches 81 run function flugel:ray_end
