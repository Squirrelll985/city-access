"""Character rendering and importable multiprocessing workers."""
from functools import lru_cache
import sys

try:
    from fontTools.ttLib import TTFont, TTLibError
except ModuleNotFoundError as exc:
    if exc.name != "fontTools":
        raise
    raise ModuleNotFoundError(
        "Missing dependency 'fonttools'.\n"
        "Notebook: %pip install fonttools\n"
        f'Terminal (same Python interpreter): "{sys.executable}" -m pip install fonttools',
        name="fontTools",
    ) from exc

import os
import random
import numpy as np
import cv2
import time
from PIL import Image, ImageDraw, ImageFont
from tqdm import tqdm
from multiprocessing import Process, Value, current_process, Lock

# Import necessary libraries

# Define a function to generate a sample image with a character using a given font
from PIL import Image, ImageDraw, ImageFont
import numpy as np
import random
import cv2

def generate_sample(char, font_path):
    image_size = (64, 64)  # Set the image size to 64x64 pixels
    background_color = (255, 255, 255)  # White background color

    # Create a new image with the specified size and background color
    image = Image.new('RGB', image_size, background_color)
    draw = ImageDraw.Draw(image)  # Create a drawing object for the image

    # Dynamically adjust the font size to fit the character within the image
    max_font_size = 48
    min_font_size = 10
    font_size = max_font_size
    font = ImageFont.truetype(font_path, font_size)

    # Gradually reduce the font size until the text fits within the image
    while font_size >= min_font_size:
        bbox = draw.textbbox((0, 0), char, font=font)  # Get the bounding box of the text
        text_width = bbox[2] - bbox[0]  # Calculate text width
        text_height = bbox[3] - bbox[1]  # Calculate text height

        if text_width <= image_size[0] and text_height <= image_size[1]:  # Check if text fits within image
            break
        font_size -= 1  # Decrease font size
        font = ImageFont.truetype(font_path, font_size)  # Update the font with the new size

    # Check if the final font size fits, if not return an empty image to avoid errors
    if font_size < min_font_size:
        print("Character cannot fit into the image size")
        return image  # Return a blank image if the character cannot fit

    # Calculate the centered position for the text
    position = ((image_size[0] - text_width) // 2 - bbox[0], (image_size[1] - text_height) // 2 - bbox[1])
    draw.text(position, char, fill=(0, 0, 0), font=font)  # Draw the character on the image

    # Convert the image to a NumPy array and add random noise
    image_np = np.array(image)
    noise_level = 10  # Set noise level
    noise = np.random.randint(-noise_level, noise_level, image_np.shape, dtype='int16')  # Generate noise
    noisy_image_np = np.clip(image_np + noise, 0, 255).astype('uint8')  # Add noise to the image and clip the values

    # Randomly apply erosion or dilation operation to the image
    kernel = np.ones((3, 3), np.uint8)  # Define a 3x3 kernel for morphology operations
    processed_image_np = noisy_image_np
    if random.random() < 0.5:  # Randomly decide whether to apply erosion
        processed_image_np = cv2.erode(noisy_image_np, kernel, iterations=1)

    # Convert the NumPy array back to an image
    processed_image = Image.fromarray(processed_image_np)
    if char not in '._＿':  # If character is not one of these, apply random rotation
        rotation_angle = random.uniform(-5, 5)  # Random rotation angle between -5 and 5 degrees
        processed_image = processed_image.rotate(rotation_angle, expand=False, fillcolor=background_color)  # Rotate image

    return processed_image  # Return the final processed image

# Function to determine if an image is blank (using grayscale variance method)
def is_blank_image(image, threshold=50):
    gray_image = np.array(image.convert('L'))  # Convert image to grayscale
    variance = gray_image.var()  # Calculate variance of the grayscale image
    return variance < threshold  # Return True if variance is below the threshold (indicating blank image)

def label_to_folder(label):
    """Use a unique, case-insensitive-filesystem-safe name for each character."""
    return f"u{ord(label):06x}"


def folder_to_label(folder_name):
    """Decode generated class folders; accept literal names from existing datasets."""
    if len(folder_name) == 7 and folder_name.startswith("u"):
        try:
            return chr(int(folder_name[1:], 16))
        except ValueError:
            pass
    return folder_name


# Define function to save generated sample image
def save_sample(image, label):
    folder_name = os.path.join("./generate_data", label_to_folder(label))  # Define folder path for the label
    os.makedirs(folder_name, exist_ok=True)  # Create the folder if it doesn't exist
    file_count = len(os.listdir(folder_name))  # Count number of existing files in the folder
    file_name = f"{file_count}.png"  # Define the new file name
    file_path = os.path.join(folder_name, file_name)  # Get the complete file path
    image.save(file_path)  # Save the image to the specified path

# Function to check if a character is supported by the font
@lru_cache(maxsize=None)
def font_codepoints(font_path):
    with TTFont(font_path, fontNumber=0) as font:
        cmap = font.getBestCmap() or {}
        return frozenset(code for code, glyph in cmap.items() if glyph != ".notdef")

def is_char_supported(char, font_path, font_size=48):
    try:
        return ord(char) in font_codepoints(font_path)
    except (OSError, TTLibError):
        return False

# Function to process a subset of labels
def process_labels(labels, font_files, count, progress, lock):
    for char in labels:
        supported = [path for path in font_files if is_char_supported(char, path)]
        if not supported:
            raise ValueError(f"No supplied font supports character {char!r}")
        font_paths = random.choices(supported, k=count)  # Randomly choose fonts from the font files
        for font_path in font_paths:
            # Retry randomly, then try each supported font as a fallback.
            candidates = [font_path] + random.choices(supported, k=10) + supported
            for candidate in candidates:
                image = generate_sample(char, candidate)
                if is_blank_image(image):
                    continue

                save_sample(image, char)
                with lock:
                    progress.value += 1
                break
            else:
                raise RuntimeError(
                    f"Cannot generate a non-blank sample for {char!r}"
                )
