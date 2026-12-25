class_name UiTheme
extends RefCounted
## Unified dark-fantasy palette, Cinzel/Inter typography, and ornate style builders.

const GOLD: Color = Color(0.84, 0.68, 0.38)
const GOLD_DIM: Color = Color(0.55, 0.44, 0.25)
const CYAN: Color = Color(0.35, 0.88, 1.0)
const VIOLET: Color = Color(0.76, 0.60, 1.0)
const CRIMSON: Color = Color(0.95, 0.32, 0.32)
const EMERALD: Color = Color(0.38, 0.92, 0.66)
const PANEL: Color = Color(0.025, 0.045, 0.105, 0.94)
const PANEL_INNER: Color = Color(0.04, 0.075, 0.16, 0.88)
const TEXT: Color = Color(0.93, 0.95, 1.0)
const TEXT_MUTED: Color = Color(0.68, 0.74, 0.86)

static var _display_font: Font = null
static var _body_font: Font = null

static func display_font() -> Font:
	if _display_font == null and ResourceLoader.exists("res://assets/fonts/cinzel.ttf"):
		_display_font = load("res://assets/fonts/cinzel.ttf") as Font
	return _display_font

static func body_font() -> Font:
	if _body_font == null and ResourceLoader.exists("res://assets/fonts/inter.ttf"):
		_body_font = load("res://assets/fonts/inter.ttf") as Font
	return _body_font

static func panel_style(border: Color = GOLD, bg: Color = PANEL, radius: int = 10, pad: int = 18) -> StyleBoxFlat:
	var style := StyleBoxFlat.new()
	style.bg_color = bg
	style.border_color = border
	style.set_border_width_all(2)
	style.set_corner_radius_all(radius)
	style.set_content_margin_all(pad)
	style.shadow_color = Color(0, 0, 0, 0.65)
	style.shadow_size = 14
	return style

static func button_style(hover: bool = false, accent: Color = CYAN) -> StyleBoxFlat:
	var style := StyleBoxFlat.new()
	style.bg_color = Color(0.06, 0.20, 0.38, 0.96) if hover else Color(0.035, 0.075, 0.16, 0.90)
	style.border_color = accent if hover else GOLD_DIM
	style.set_border_width_all(2 if hover else 1)
	style.set_corner_radius_all(8)
	style.set_content_margin_all(10)
	if hover:
		style.shadow_color = Color(accent.r, accent.g, accent.b, 0.45)
		style.shadow_size = 8
	return style

static func make_button(text: String, font_size: int = 20, min_size: Vector2 = Vector2(220, 48), is_display: bool = true) -> Button:
	var button := Button.new()
	button.text = text
	var f: Font = display_font() if is_display else body_font()
	if f != null:
		button.add_theme_font_override("font", f)
	button.add_theme_font_size_override("font_size", font_size)
	button.add_theme_color_override("font_color", TEXT)
	button.add_theme_color_override("font_hover_color", Color.WHITE)
	button.add_theme_color_override("font_disabled_color", Color(0.45, 0.50, 0.62, 0.7))
	button.add_theme_stylebox_override("normal", button_style(false))
	button.add_theme_stylebox_override("hover", button_style(true))
	button.add_theme_stylebox_override("pressed", button_style(true))
	button.add_theme_stylebox_override("disabled", button_style(false))
	button.add_theme_stylebox_override("focus", StyleBoxEmpty.new())
	button.custom_minimum_size = min_size
	return button

static func make_label(text: String, font_size: int = 20, color: Color = TEXT, is_display: bool = false) -> Label:
	var label := Label.new()
	label.text = text
	var f: Font = display_font() if is_display else body_font()
	if f != null:
		label.add_theme_font_override("font", f)
	label.add_theme_font_size_override("font_size", font_size)
	label.add_theme_color_override("font_color", color)
	label.add_theme_color_override("font_shadow_color", Color(0, 0, 0, 0.92))
	label.add_theme_constant_override("shadow_offset_x", 2)
	label.add_theme_constant_override("shadow_offset_y", 2)
	return label

static func make_title(text: String, font_size: int = 30, color: Color = GOLD) -> Label:
	return make_label(text, font_size, color, true)

static func background(path: String) -> TextureRect:
	var rect := TextureRect.new()
	if ResourceLoader.exists(path):
		rect.texture = load(path)
	rect.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	rect.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_COVERED
	rect.set_anchors_preset(Control.PRESET_FULL_RECT)
	return rect
