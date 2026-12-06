import pygame
import sys

pygame.init()

screen = pygame.display.set_mode(
    (0, 0),
    pygame.FULLSCREEN
)

pygame.display.set_caption("TCL Python - Pygame Test")

clock = pygame.time.Clock()

running = True
x = 100
y = 100

while running:
    for event in pygame.event.get():
        if event.type == pygame.QUIT:
            running = False

        if event.type == pygame.KEYDOWN:
            if event.key == pygame.K_ESCAPE:
                running = False

    screen.fill((25, 25, 35))

    pygame.draw.circle(
        screen,
        (80, 180, 255),
        (x, y),
        50
    )

    pygame.display.flip()
    clock.tick(60)

pygame.quit()
sys.exit()
