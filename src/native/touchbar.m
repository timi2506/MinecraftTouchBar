#import <Cocoa/Cocoa.h>
#import <math.h>

// -------------------------------------------------------------
// Default Embedded Minecraft Sprites (Raw PNGs)
// Ensures icons ALWAYS render immediately even before Minecraft
// resource manager has loaded.
// -------------------------------------------------------------
static const unsigned char s_default_heart_png[] = {
    0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a, 0x00, 0x00, 0x00, 0x0d, 0x49, 0x48, 0x44, 0x52,
    0x00, 0x00, 0x00, 0x09, 0x00, 0x00, 0x00, 0x09, 0x08, 0x06, 0x00, 0x00, 0x00, 0xe0, 0x91, 0x06,
    0x10, 0x00, 0x00, 0x00, 0x32, 0x49, 0x44, 0x41, 0x54, 0x78, 0xda, 0x63, 0x20, 0x09, 0xfc, 0x17,
    0x16, 0xfe, 0x0f, 0xc2, 0xc8, 0x6c, 0x4c, 0x05, 0x27, 0x4e, 0x80, 0x24, 0x30, 0x30, 0xba, 0x29,
    0xf8, 0x15, 0xed, 0xc6, 0xa1, 0x60, 0x37, 0xba, 0x95, 0xbb, 0x09, 0x28, 0x40, 0x28, 0xc4, 0xad,
    0x00, 0x53, 0x21, 0x03, 0x39, 0x00, 0x00, 0xba, 0xd1, 0x48, 0x57, 0x32, 0x44, 0x93, 0x7a, 0x00,
    0x00, 0x00, 0x00, 0x49, 0x45, 0x4e, 0x44, 0xae, 0x42, 0x60, 0x82
};
static const NSUInteger s_default_heart_png_len = 107;

static const unsigned char s_default_food_png[] = {
    0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a, 0x00, 0x00, 0x00, 0x0d, 0x49, 0x48, 0x44, 0x52,
    0x00, 0x00, 0x00, 0x09, 0x00, 0x00, 0x00, 0x09, 0x08, 0x06, 0x00, 0x00, 0x00, 0xe0, 0x91, 0x06,
    0x10, 0x00, 0x00, 0x00, 0x4a, 0x49, 0x44, 0x41, 0x54, 0x78, 0xda, 0x63, 0x20, 0x09, 0x5c, 0xd1,
    0xd2, 0xfa, 0xbf, 0x49, 0x42, 0xe2, 0x3f, 0x5e, 0x05, 0xf7, 0x37, 0xf6, 0xff, 0x07, 0xd1, 0x3b,
    0x5a, 0x22, 0xb0, 0x2b, 0x04, 0x9a, 0x00, 0x57, 0x30, 0x37, 0xd7, 0x19, 0xb7, 0xc2, 0x44, 0x1b,
    0xe9, 0xff, 0xd5, 0x81, 0xba, 0x20, 0x45, 0x60, 0x0c, 0x12, 0xc3, 0xa7, 0x10, 0x8c, 0x89, 0xf2,
    0xc8, 0xa3, 0xab, 0xab, 0x88, 0x53, 0xf8, 0xff, 0xfb, 0x9d, 0xff, 0x44, 0x07, 0x0f, 0x00, 0x65,
    0xb5, 0x2e, 0xa1, 0x58, 0x7e, 0x4d, 0x71, 0x00, 0x00, 0x00, 0x00, 0x49, 0x45, 0x4e, 0x44, 0xae,
    0x42, 0x60, 0x82
};
static const NSUInteger s_default_food_png_len = 131;

static const unsigned char s_default_armor_png[] = {
    0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a, 0x00, 0x00, 0x00, 0x0d, 0x49, 0x48, 0x44, 0x52,
    0x00, 0x00, 0x00, 0x09, 0x00, 0x00, 0x00, 0x09, 0x08, 0x06, 0x00, 0x00, 0x00, 0xe0, 0x91, 0x06,
    0x10, 0x00, 0x00, 0x00, 0x41, 0x49, 0x44, 0x41, 0x54, 0x78, 0xda, 0x63, 0x80, 0x82, 0xff, 0x60,
    0x0c, 0x07, 0x98, 0x62, 0xff, 0x9f, 0x3d, 0xff, 0xf4, 0x7f, 0xc7, 0xce, 0x23, 0x60, 0x41, 0x5c,
    0x62, 0x20, 0x0e, 0x1c, 0xa3, 0xf1, 0x11, 0x8a, 0x32, 0xb3, 0x0a, 0x10, 0x12, 0x08, 0x0c, 0x12,
    0x47, 0xb5, 0x12, 0x21, 0x89, 0x69, 0x0a, 0xf5, 0x15, 0x81, 0xec, 0x47, 0xc7, 0x70, 0x45, 0x28,
    0x0a, 0x61, 0x18, 0x3d, 0x8c, 0x00, 0x6a, 0x3b, 0x8a, 0xe1, 0xe5, 0x7b, 0x12, 0xe4, 0x00, 0x00,
    0x00, 0x00, 0x49, 0x45, 0x4e, 0x44, 0xae, 0x42, 0x60, 0x82
};
static const NSUInteger s_default_armor_png_len = 122;

static const unsigned char s_default_chat_png[] = {
    0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a, 0x00, 0x00, 0x00, 0x0d, 0x49, 0x48, 0x44, 0x52,
    0x00, 0x00, 0x00, 0x14, 0x00, 0x00, 0x00, 0x14, 0x08, 0x03, 0x00, 0x00, 0x00, 0xba, 0x57, 0xed,
    0x3f, 0x00, 0x00, 0x00, 0x12, 0x50, 0x4c, 0x54, 0x45, 0x00, 0x00, 0x00, 0x98, 0xd0, 0xe7, 0xc3,
    0xf1, 0xf4, 0xff, 0xff, 0xff, 0x84, 0xbc, 0xd3, 0xa6, 0x9f, 0x9f, 0xf6, 0x5c, 0x25, 0xf3, 0x00,
    0x00, 0x00, 0x01, 0x74, 0x52, 0x4e, 0x53, 0x00, 0x40, 0xe6, 0xd8, 0x66, 0x00, 0x00, 0x00, 0x40,
    0x49, 0x44, 0x41, 0x54, 0x78, 0xda, 0xad, 0xce, 0x41, 0x0a, 0x00, 0x20, 0x0c, 0x03, 0xc1, 0x24,
    0x9a, 0xff, 0x7f, 0x59, 0x10, 0xa9, 0x81, 0xde, 0xc4, 0x39, 0x2e, 0x2d, 0x04, 0x3f, 0x50, 0x07,
    0xa3, 0x8d, 0x72, 0xab, 0x46, 0x51, 0xc6, 0xb9, 0x65, 0xcc, 0xcb, 0x97, 0x77, 0xd5, 0xa1, 0x72,
    0x66, 0x1f, 0x6a, 0x56, 0x33, 0xb2, 0xd2, 0x1b, 0x02, 0x69, 0x34, 0xd3, 0xe8, 0x8c, 0x8f, 0x16,
    0x53, 0x36, 0x01, 0x77, 0x3a, 0xd3, 0x67, 0x52, 0x00, 0x00, 0x00, 0x00, 0x49, 0x45, 0x4e, 0x44,
    0xae, 0x42, 0x60, 0x82
};
static const NSUInteger s_default_chat_png_len = 164;

static const unsigned char s_default_spyglass_png[] = {
    0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a, 0x00, 0x00, 0x00, 0x0d, 0x49, 0x48, 0x44, 0x52,
    0x00, 0x00, 0x00, 0x10, 0x00, 0x00, 0x00, 0x10, 0x08, 0x03, 0x00, 0x00, 0x00, 0x28, 0x2d, 0x0f,
    0x53, 0x00, 0x00, 0x00, 0x2a, 0x50, 0x4c, 0x54, 0x45, 0x00, 0x00, 0x00, 0xff, 0xff, 0xff, 0xf4,
    0xe0, 0x63, 0x68, 0xbd, 0xbd, 0xde, 0x92, 0x3a, 0xbd, 0x6a, 0x28, 0x33, 0x90, 0x90, 0xa8, 0x5f,
    0x58, 0xa0, 0x56, 0x11, 0x7e, 0x3f, 0x39, 0x1e, 0x65, 0x66, 0x55, 0x29, 0x25, 0x53, 0x2b, 0x0b,
    0x33, 0x17, 0x12, 0xdd, 0xb1, 0x07, 0x8b, 0x00, 0x00, 0x00, 0x01, 0x74, 0x52, 0x4e, 0x53, 0x00,
    0x40, 0xe6, 0xd8, 0x66, 0x00, 0x00, 0x00, 0x52, 0x49, 0x44, 0x41, 0x54, 0x78, 0xda, 0x7d, 0xc8,
    0x3b, 0x16, 0xc0, 0x20, 0x08, 0x05, 0x51, 0xc2, 0x47, 0x41, 0x7c, 0xfb, 0xdf, 0x6e, 0x4e, 0x9a,
    0x80, 0x8d, 0xd3, 0xdd, 0xa1, 0x4b, 0x6a, 0x76, 0x7a, 0x0d, 0xe9, 0xc7, 0x79, 0xc8, 0xd3, 0x8e,
    0x2b, 0xaf, 0x21, 0xa2, 0xcd, 0xdf, 0x59, 0xff, 0x08, 0x7e, 0x58, 0x99, 0xcb, 0x93, 0x59, 0xcd,
    0x76, 0x79, 0x46, 0x37, 0xe5, 0x8c, 0x4c, 0x94, 0xb7, 0x23, 0x13, 0x54, 0x36, 0x73, 0x74, 0x87,
    0xf9, 0xa6, 0x16, 0x22, 0x40, 0x47, 0x00, 0xdd, 0x7a, 0x01, 0x26, 0xda, 0x02, 0x5d, 0x85, 0x37,
    0x0e, 0x0c, 0x00, 0x00, 0x00, 0x00, 0x49, 0x45, 0x4e, 0x44, 0xae, 0x42, 0x60, 0x82
};
static const NSUInteger s_default_spyglass_png_len = 206;

static NSImage *s_heartImg = nil;
static NSImage *s_foodImg = nil;
static NSImage *s_armorImg = nil;
static NSImage *s_chatImg = nil;
static NSImage *s_perspectiveImg = nil;

typedef void (*TouchBarCallback)(int actionType, int intValue, const char* strValue);

enum {
    TB_ACTION_HOTBAR = 1,
    TB_ACTION_PERSPECTIVE = 2,
    TB_ACTION_CHAT = 3,
    TB_ACTION_MACRO = 4,
    TB_ACTION_MENU = 5,
    TB_ACTION_CLOSE_MENU = 6,
    TB_ACTION_LIVE_ACTIVITY_DISMISS = 7,
    TB_ACTION_LIVE_ACTIVITY_BUTTON = 8,
    TB_ACTION_MOD_ACTION = 9,
    TB_ACTION_KEY_PRESS = 10,
    TB_ACTION_KEY_RELEASE = 11,
    TB_ACTION_DEBUG_COMBO = 12,
    TB_ACTION_LIVE_ACTIVITY_MINIMIZE = 13,
    TB_ACTION_LIVE_ACTIVITY_EXPAND = 14,
    TB_ACTION_PLUGIN_CONTROL_CLICK = 15,
    TB_ACTION_PLUGIN_CONTROL_PRESS = 16,
    TB_ACTION_PLUGIN_CONTROL_RELEASE = 17
};

static inline void fillRectOver(NSRect rect) {
    NSRectFillUsingOperation(rect, NSCompositingOperationSourceOver);
}

static const CGFloat kTouchBarItemHeight = 30.0;

static NSColor *colorFromArgb(int argb) {
    CGFloat a = ((argb >> 24) & 0xFF) / 255.0;
    CGFloat r = ((argb >> 16) & 0xFF) / 255.0;
    CGFloat g = ((argb >> 8) & 0xFF) / 255.0;
    CGFloat b = (argb & 0xFF) / 255.0;
    if (a <= 0.01) a = 1.0;
    return [NSColor colorWithCalibratedRed:r green:g blue:b alpha:a];
}

static NSColor *lerpColor(NSColor *c1, NSColor *c2, CGFloat t) {
    NSColor *s1 = [c1 colorUsingColorSpace:[NSColorSpace genericRGBColorSpace]] ?: c1;
    NSColor *s2 = [c2 colorUsingColorSpace:[NSColorSpace genericRGBColorSpace]] ?: c2;
    CGFloat r = s1.redComponent + (s2.redComponent - s1.redComponent) * t;
    CGFloat g = s1.greenComponent + (s2.greenComponent - s1.greenComponent) * t;
    CGFloat b = s1.blueComponent + (s2.blueComponent - s1.blueComponent) * t;
    CGFloat a = s1.alphaComponent + (s2.alphaComponent - s1.alphaComponent) * t;
    return [NSColor colorWithCalibratedRed:r green:g blue:b alpha:a];
}

static NSImage *crispTouchBarIcon(NSImage *src, CGFloat ptSize) {
    if (!src) return nil;
    return [NSImage imageWithSize:NSMakeSize(ptSize, ptSize) flipped:NO drawingHandler:^BOOL(NSRect dstRect) {
        [[NSGraphicsContext currentContext] setImageInterpolation:NSImageInterpolationNone];
        [src drawInRect:dstRect fromRect:NSZeroRect operation:NSCompositingOperationSourceOver fraction:1.0];
        return YES;
    }];
}

// style: 1 = RING (circular gauge), 2 = BAR (horizontal pill gauge)
static void drawProgressIndicator(NSRect rect, float progress, int style, NSColor *color) {
    if (progress < 0.0f || style == 0) return;
    float p = MAX(0.0f, MIN(1.0f, progress));
    NSColor *accent = color ?: [NSColor colorWithCalibratedRed:0.35 green:0.88 blue:1.0 alpha:1.0];

    if (style == 1) {
        CGFloat size = MIN(rect.size.width, rect.size.height);
        CGFloat cx = NSMidX(rect);
        CGFloat cy = NSMidY(rect);
        CGFloat radius = MAX(2.0, size / 2.0 - 1.5);

        CGContextRef ctx = [[NSGraphicsContext currentContext] CGContext];
        CGContextSaveGState(ctx);
        CGContextSetLineCap(ctx, kCGLineCapRound);
        CGContextSetLineWidth(ctx, 2.2);

        [[[NSColor whiteColor] colorWithAlphaComponent:0.18] setStroke];
        CGContextAddArc(ctx, cx, cy, radius, 0, (CGFloat)(2.0 * M_PI), 0);
        CGContextStrokePath(ctx);

        if (p > 0.005f) {
            [accent setStroke];
            CGFloat startA = (CGFloat)(-M_PI_2);
            CGFloat endA = startA + (CGFloat)(2.0 * M_PI * p);
            CGContextAddArc(ctx, cx, cy, radius, startA, endA, 0);
            CGContextStrokePath(ctx);
        }
        CGContextRestoreGState(ctx);
    } else if (style == 2) {
        CGFloat barH = MIN(6.0, rect.size.height);
        NSRect trackRect = NSMakeRect(rect.origin.x, NSMidY(rect) - barH / 2.0, rect.size.width, barH);
        NSBezierPath *track = [NSBezierPath bezierPathWithRoundedRect:trackRect xRadius:barH / 2.0 yRadius:barH / 2.0];
        [[[NSColor whiteColor] colorWithAlphaComponent:0.16] setFill];
        [track fill];

        CGFloat fillW = trackRect.size.width * p;
        if (fillW > 1.0) {
            NSRect fillRect = NSMakeRect(trackRect.origin.x, trackRect.origin.y, fillW, barH);
            NSBezierPath *fill = [NSBezierPath bezierPathWithRoundedRect:fillRect xRadius:barH / 2.0 yRadius:barH / 2.0];
            [accent setFill];
            [fill fill];
        }
    }
}

// -------------------------------------------------------------
// Custom Button Definition
// -------------------------------------------------------------
@interface CustomTouchBarButtonDef : NSObject
@property (nonatomic, copy) NSString *identifier;
@property (nonatomic, copy) NSString *label;
@property (nonatomic, copy) NSString *payload;
@property (nonatomic, assign) int actionType;
@property (nonatomic, assign) int intValue;
@property (nonatomic, assign) int iconOnly;
@property (nonatomic, assign) BOOL holdable;
@property (nonatomic, assign) BOOL isPluginControl;
@property (nonatomic, assign) BOOL toggleActive;
@property (nonatomic, assign) float progress;
@property (nonatomic, strong) NSColor *bgColor;
@property (nonatomic, strong) NSColor *activeBgColor;
@property (nonatomic, strong) NSColor *progressColor;
@property (nonatomic, strong) NSImage *icon;
@end

@implementation CustomTouchBarButtonDef
- (instancetype)init {
    self = [super init];
    if (self) {
        _progress = -1.0f;
    }
    return self;
}
@end

// -------------------------------------------------------------
// Native macOS Touch Bar Button (NSButton with crisp MC icon)
// -------------------------------------------------------------
@interface MinecraftButton : NSButton
@property (nonatomic, copy) void (^onClick)(void);
@property (nonatomic, strong) NSImage *icon;
@property (nonatomic, strong) NSColor *customBgColor;
@property (nonatomic, strong) NSColor *activeBgColor;
@property (nonatomic, assign) BOOL toggleActive;
@property (nonatomic, assign) float progress;
@property (nonatomic, strong) NSColor *progressColor;
@property (nonatomic, assign) CGFloat minButtonWidth;
@property (nonatomic, strong) NSLayoutConstraint *heightConstraint;
@property (nonatomic, assign) NSTimeInterval lastClickTime;
@property (nonatomic, strong) NSView *progressTrackView;
@property (nonatomic, strong) NSView *progressFillView;
- (instancetype)initWithTitle:(NSString *)title;
@end

@implementation MinecraftButton

- (instancetype)initWithTitle:(NSString *)title {
    self = [super initWithFrame:NSZeroRect];
    if (self) {
        self.title = title ?: @"";
        self.bezelStyle = NSBezelStyleRounded;
        self.bordered = YES;
        self.buttonType = NSButtonTypeMomentaryPushIn;
        self.imageHugsTitle = YES;
        self.imageScaling = NSImageScaleNone;
        self.font = [NSFont systemFontOfSize:13.0 weight:NSFontWeightMedium];
        self.target = self;
        self.action = @selector(onNativeButtonAction:);
        self.wantsLayer = YES;
        self.lastClickTime = 0;
        self.minButtonWidth = 34.0;
        self.progress = -1.0f;
        self.toggleActive = NO;
        self.heightConstraint = [self.heightAnchor constraintEqualToConstant:kTouchBarItemHeight];
        self.heightConstraint.priority = NSLayoutPriorityRequired;
        self.heightConstraint.active = YES;
        [self setContentHuggingPriority:NSLayoutPriorityRequired forOrientation:NSLayoutConstraintOrientationHorizontal];
        [self setContentCompressionResistancePriority:NSLayoutPriorityDefaultHigh forOrientation:NSLayoutConstraintOrientationHorizontal];
        [self setContentHuggingPriority:NSLayoutPriorityRequired forOrientation:NSLayoutConstraintOrientationVertical];
        [self setContentCompressionResistancePriority:NSLayoutPriorityRequired forOrientation:NSLayoutConstraintOrientationVertical];
        [self updateNativeAppearance];
    }
    return self;
}

- (void)updateNativeAppearance {
    if (self.icon && self.title.length == 0) {
        self.imagePosition = NSImageOnly;
    } else if (self.icon) {
        self.imagePosition = NSImageLeft;
    } else {
        self.imagePosition = NSNoImage;
    }
    if (self.toggleActive) {
        self.bezelColor = self.activeBgColor ?: [NSColor colorWithCalibratedRed:0.16 green:0.54 blue:0.24 alpha:1.0];
    } else {
        self.bezelColor = self.customBgColor;
    }
}

- (void)setTitle:(NSString *)title {
    [super setTitle:title ?: @""];
    [self updateNativeAppearance];
}

- (void)setIcon:(NSImage *)icon {
    _icon = icon;
    if (icon && icon.isTemplate) {
        self.image = icon;
        if (@available(macOS 10.14, *)) {
            self.contentTintColor = [NSColor whiteColor];
        }
    } else {
        self.image = crispTouchBarIcon(icon, 18.0);
        if (@available(macOS 10.14, *)) {
            self.contentTintColor = nil;
        }
    }
    [self updateNativeAppearance];
}

- (void)setCustomBgColor:(NSColor *)customBgColor {
    _customBgColor = customBgColor;
    [self updateNativeAppearance];
}

- (void)setActiveBgColor:(NSColor *)activeBgColor {
    _activeBgColor = activeBgColor;
    [self updateNativeAppearance];
}

- (void)setToggleActive:(BOOL)toggleActive {
    _toggleActive = toggleActive;
    [self updateNativeAppearance];
}

- (void)setProgress:(float)progress {
    _progress = progress;
    [self setNeedsLayout:YES];
}

- (void)onNativeButtonAction:(id)sender {
    NSTimeInterval now = [NSDate timeIntervalSinceReferenceDate];
    if (now - self.lastClickTime < 0.25) {
        return;
    }
    self.lastClickTime = now;
    if (self.onClick) {
        self.onClick();
    }
}

- (NSSize)intrinsicContentSize {
    NSSize base = [super intrinsicContentSize];
    if (self.icon && self.title.length == 0) {
        return NSMakeSize(MAX(34.0, ceil(base.width)), kTouchBarItemHeight);
    }
    CGFloat minW = self.minButtonWidth > 0 ? self.minButtonWidth : 34.0;
    return NSMakeSize(MAX(ceil(base.width), minW), kTouchBarItemHeight);
}

- (void)layout {
    [super layout];
    if (self.progress >= 0.0f) {
        if (!self.progressTrackView) {
            self.progressTrackView = [[NSView alloc] initWithFrame:NSZeroRect];
            self.progressTrackView.wantsLayer = YES;
            self.progressTrackView.layer.backgroundColor = [[NSColor colorWithCalibratedWhite:0.0 alpha:0.45] CGColor];
            self.progressTrackView.layer.cornerRadius = 1.0;
            [self addSubview:self.progressTrackView];
        }
        if (!self.progressFillView) {
            self.progressFillView = [[NSView alloc] initWithFrame:NSZeroRect];
            self.progressFillView.wantsLayer = YES;
            self.progressFillView.layer.cornerRadius = 1.0;
            [self addSubview:self.progressFillView];
        }
        CGFloat w = MAX(0.0, self.bounds.size.width - 8.0);
        CGFloat py = MAX(0.0, self.bounds.size.height - 4.0);
        CGFloat p = MAX(0.0f, MIN(1.0f, self.progress));
        self.progressTrackView.hidden = NO;
        self.progressFillView.hidden = (p <= 0.005f);
        self.progressTrackView.frame = NSMakeRect(4.0, py, w, 2.0);
        self.progressFillView.frame = NSMakeRect(4.0, py, w * p, 2.0);
        self.progressFillView.layer.backgroundColor = [(self.progressColor ?: [NSColor colorWithCalibratedRed:0.33 green:0.92 blue:1.0 alpha:1.0]) CGColor];
    } else {
        if (self.progressTrackView) self.progressTrackView.hidden = YES;
        if (self.progressFillView) self.progressFillView.hidden = YES;
    }
}

@end

// -------------------------------------------------------------
// Holdable Native Touch Bar Key Button (uses NSButtonCell highlight
// tracking so holding works reliably even inside NSScrollView)
// -------------------------------------------------------------
@interface MinecraftHoldButtonCell : NSButtonCell
@property (nonatomic, copy) void (^onHighlightChanged)(BOOL highlighted);
@end

@implementation MinecraftHoldButtonCell
- (void)setHighlighted:(BOOL)flag {
    BOOL changed = (self.isHighlighted != flag);
    [super setHighlighted:flag];
    if (changed && self.onHighlightChanged) {
        self.onHighlightChanged(flag);
    }
}
@end

@interface MinecraftHoldKeyButton : NSButton
@property (nonatomic, copy) NSString *label;
@property (nonatomic, strong) NSColor *customBgColor;
@property (nonatomic, assign) BOOL isPressed;
@property (nonatomic, copy) void (^onPress)(void);
@property (nonatomic, copy) void (^onRelease)(void);
@end

@implementation MinecraftHoldKeyButton

+ (Class)cellClass {
    return [MinecraftHoldButtonCell class];
}

- (instancetype)initWithTitle:(NSString *)title {
    self = [super initWithFrame:NSZeroRect];
    if (self) {
        _label = [title copy] ?: @"";
        _isPressed = NO;
        self.title = _label;
        self.bezelStyle = NSBezelStyleRounded;
        self.bordered = YES;
        self.buttonType = NSButtonTypeMomentaryPushIn;
        self.font = [NSFont systemFontOfSize:13.0 weight:NSFontWeightMedium];
        self.wantsLayer = YES;
        NSLayoutConstraint *hc = [self.heightAnchor constraintEqualToConstant:kTouchBarItemHeight];
        hc.priority = NSLayoutPriorityRequired;
        hc.active = YES;
        [self setContentHuggingPriority:NSLayoutPriorityRequired forOrientation:NSLayoutConstraintOrientationHorizontal];
        [self setContentCompressionResistancePriority:NSLayoutPriorityDefaultHigh forOrientation:NSLayoutConstraintOrientationHorizontal];
        [self setContentHuggingPriority:NSLayoutPriorityRequired forOrientation:NSLayoutConstraintOrientationVertical];
        [self setContentCompressionResistancePriority:NSLayoutPriorityRequired forOrientation:NSLayoutConstraintOrientationVertical];

        __weak typeof(self) weakSelf = self;
        ((MinecraftHoldButtonCell *)self.cell).onHighlightChanged = ^(BOOL highlighted) {
            if (highlighted) {
                [weakSelf pressIfNeeded];
            } else {
                [weakSelf releaseIfPressed];
            }
        };
    }
    return self;
}

- (void)setLabel:(NSString *)label {
    _label = [label copy] ?: @"";
    self.title = _label;
}

- (void)setCustomBgColor:(NSColor *)customBgColor {
    _customBgColor = customBgColor;
    if (!self.isPressed) {
        self.bezelColor = customBgColor;
    }
}

- (void)dealloc {
    if (_isPressed && _onRelease) {
        _onRelease();
    }
}

- (void)viewWillMoveToWindow:(NSWindow *)newWindow {
    [super viewWillMoveToWindow:newWindow];
    if (!newWindow) {
        [self releaseIfPressed];
    }
}

- (NSSize)intrinsicContentSize {
    NSSize base = [super intrinsicContentSize];
    return NSMakeSize(MAX(ceil(base.width), 42.0), kTouchBarItemHeight);
}

- (void)pressIfNeeded {
    if (!self.isPressed) {
        self.isPressed = YES;
        self.bezelColor = [NSColor colorWithCalibratedRed:0.15 green:0.55 blue:0.75 alpha:1.0];
        if (self.onPress) {
            self.onPress();
        }
    }
}

- (void)releaseIfPressed {
    if (self.isPressed) {
        self.isPressed = NO;
        self.bezelColor = self.customBgColor;
        if (self.onRelease) {
            self.onRelease();
        }
    }
}

@end

// -------------------------------------------------------------
// Minecraft Hotbar Slot View (Single slot with item + count)
// Correct upright item rendering and authentic slot styling!
// -------------------------------------------------------------
@interface MinecraftSlotView : NSButton
@property (nonatomic, assign) int slotIndex;
@property (nonatomic, assign) BOOL isSelected;
@property (nonatomic, strong) NSImage *itemImage;
@property (nonatomic, assign) int itemCount;
@property (nonatomic, copy) void (^onClick)(int slot);
@property (nonatomic, assign) NSTimeInterval lastClickTime;
@end

@implementation MinecraftSlotView

- (instancetype)initWithFrame:(NSRect)frame {
    self = [super initWithFrame:frame];
    if (self) {
        self.title = @"";
        self.bezelStyle = NSBezelStyleShadowlessSquare;
        self.imagePosition = NSNoImage;
        self.bordered = NO;
        self.buttonType = NSButtonTypeMomentaryPushIn;
        self.target = self;
        self.action = @selector(onSlotAction:);
        self.wantsLayer = YES;
        self.lastClickTime = 0;
        [self.widthAnchor constraintEqualToConstant:30].active = YES;
        [self.heightAnchor constraintEqualToConstant:28].active = YES;
        [self setContentHuggingPriority:NSLayoutPriorityRequired forOrientation:NSLayoutConstraintOrientationHorizontal];
        [self setContentCompressionResistancePriority:NSLayoutPriorityDefaultHigh forOrientation:NSLayoutConstraintOrientationHorizontal];
    }
    return self;
}

- (void)onSlotAction:(id)sender {
    NSTimeInterval now = [NSDate timeIntervalSinceReferenceDate];
    if (now - self.lastClickTime < 0.25) {
        return;
    }
    self.lastClickTime = now;
    if (self.onClick) {
        self.onClick(self.slotIndex);
    }
}

- (NSEdgeInsets)alignmentRectInsets {
    return NSEdgeInsetsZero;
}

- (NSSize)intrinsicContentSize {
    return NSMakeSize(30, 28);
}

- (void)drawRect:(NSRect)dirtyRect {
    NSRect bounds = self.bounds;

    // Slot dark HUD background
    [[NSColor colorWithCalibratedRed:0.11 green:0.11 blue:0.13 alpha:0.96] setFill];
    NSRectFill(bounds);

    // Subtle recessed top/left inner shadow and slot separator
    [[NSColor colorWithCalibratedWhite:0.06 alpha:0.85] setFill];
    fillRectOver(NSMakeRect(0, 0, bounds.size.width, 1.0));
    [[NSColor colorWithCalibratedWhite:0.24 alpha:0.55] setFill];
    fillRectOver(NSMakeRect(bounds.size.width - 1.0, 2.0, 1.0, MAX(0.0, bounds.size.height - 4.0)));

    // If selected, draw iconic crisp Minecraft hotbar selection frame
    if (self.isSelected) {
        [[NSColor colorWithCalibratedWhite:1.0 alpha:0.09] setFill];
        fillRectOver(bounds);

        [[NSColor colorWithCalibratedWhite:0.95 alpha:1.0] setStroke];
        NSBezierPath *selPath = [NSBezierPath bezierPathWithRect:NSInsetRect(bounds, 1.0, 1.0)];
        [selPath setLineWidth:2.0];
        [selPath stroke];

        [[NSColor colorWithCalibratedRed:0.35 green:0.35 blue:0.40 alpha:1.0] setStroke];
        NSBezierPath *innerPath = [NSBezierPath bezierPathWithRect:NSInsetRect(bounds, 2.5, 2.5)];
        [innerPath setLineWidth:1.0];
        [innerPath stroke];
    }

    // Draw item texture right-side up using CTM inverted transform (centered 20x20 with clean padding)
    if (self.itemImage) {
        CGFloat iconSz = 20.0;
        NSRect imgRect = NSMakeRect(floor((bounds.size.width - iconSz) / 2.0), floor((bounds.size.height - iconSz) / 2.0), iconSz, iconSz);
        CGContextRef ctx = [[NSGraphicsContext currentContext] CGContext];
        CGContextSaveGState(ctx);
        [[NSGraphicsContext currentContext] setImageInterpolation:NSImageInterpolationNone];
        CGContextTranslateCTM(ctx, imgRect.origin.x, imgRect.origin.y + imgRect.size.height);
        CGContextScaleCTM(ctx, 1.0, -1.0);
        [self.itemImage drawInRect:NSMakeRect(0, 0, imgRect.size.width, imgRect.size.height)
                          fromRect:NSZeroRect
                         operation:NSCompositingOperationSourceOver
                          fraction:1.0];
        CGContextRestoreGState(ctx);
    }

    // Draw item count at bottom-right corner
    if (self.itemCount > 1) {
        NSString *countStr = [NSString stringWithFormat:@"%d", self.itemCount];
        NSDictionary *shadowAttrs = @{
            NSFontAttributeName: [NSFont monospacedDigitSystemFontOfSize:9.5 weight:NSFontWeightBlack],
            NSForegroundColorAttributeName: [NSColor colorWithCalibratedWhite:0.06 alpha:1.0]
        };
        NSDictionary *textAttrs = @{
            NSFontAttributeName: [NSFont monospacedDigitSystemFontOfSize:9.5 weight:NSFontWeightBlack],
            NSForegroundColorAttributeName: [NSColor whiteColor]
        };

        NSSize strSize = [countStr sizeWithAttributes:textAttrs];
        CGFloat x = bounds.size.width - strSize.width - 3.0;
        CGFloat y = bounds.size.height - strSize.height - 2.0;

        [countStr drawAtPoint:NSMakePoint(x + 1, y + 1) withAttributes:shadowAttrs];
        [countStr drawAtPoint:NSMakePoint(x, y) withAttributes:textAttrs];
    }
}

@end

// -------------------------------------------------------------
// Minecraft Hotbar Container
// -------------------------------------------------------------
@interface MinecraftHotbarContainerView : NSStackView
@property (nonatomic, strong) NSMutableArray<MinecraftSlotView*> *slotViews;
@property (nonatomic, strong) NSLayoutConstraint *widthConstraint;
- (void)updateExactWidth;
@end

@implementation MinecraftHotbarContainerView

- (instancetype)init {
    self = [super init];
    if (self) {
        self.orientation = NSUserInterfaceLayoutOrientationHorizontal;
        self.alignment = NSLayoutAttributeCenterY;
        self.spacing = 0.0;
        self.edgeInsets = NSEdgeInsetsMake(1, 1, 1, 1);
        self.wantsLayer = YES;
        self.translatesAutoresizingMaskIntoConstraints = NO;
        _slotViews = [NSMutableArray array];
        NSLayoutConstraint *hc = [self.heightAnchor constraintEqualToConstant:kTouchBarItemHeight];
        hc.priority = NSLayoutPriorityRequired;
        hc.active = YES;
        _widthConstraint = [self.widthAnchor constraintEqualToConstant:32.0];
        _widthConstraint.priority = NSLayoutPriorityRequired;
        _widthConstraint.active = YES;
        [self setContentHuggingPriority:NSLayoutPriorityRequired forOrientation:NSLayoutConstraintOrientationHorizontal];
        [self setContentCompressionResistancePriority:NSLayoutPriorityRequired forOrientation:NSLayoutConstraintOrientationHorizontal];
    }
    return self;
}

- (void)updateExactWidth {
    CGFloat w = MAX(32.0, self.slotViews.count * 30.0 + 2.0);
    if (self.widthConstraint) {
        self.widthConstraint.constant = w;
    }
    [self invalidateIntrinsicContentSize];
}

- (void)drawRect:(NSRect)dirtyRect {
    NSRect bounds = self.bounds;
    [[NSColor colorWithCalibratedRed:0.08 green:0.08 blue:0.10 alpha:0.98] setFill];
    NSBezierPath *bg = [NSBezierPath bezierPathWithRoundedRect:bounds xRadius:3.5 yRadius:3.5];
    [bg fill];

    [[NSColor colorWithCalibratedRed:0.22 green:0.22 blue:0.26 alpha:1.0] setStroke];
    NSBezierPath *rim = [NSBezierPath bezierPathWithRoundedRect:NSInsetRect(bounds, 0.5, 0.5) xRadius:3.5 yRadius:3.5];
    [rim setLineWidth:1.0];
    [rim stroke];
}

@end

// -------------------------------------------------------------
// Minecraft Stats View (Health, Hunger, Armor with custom sprites)
// Directly renders Minecraft pixel sprites and bold text values.
// -------------------------------------------------------------
@interface MinecraftTouchBarStatsView : NSView
@property (nonatomic, assign) float health;
@property (nonatomic, assign) float maxHealth;
@property (nonatomic, assign) int food;
@property (nonatomic, assign) int armor;
@end

@implementation MinecraftTouchBarStatsView

- (instancetype)init {
    self = [super initWithFrame:NSZeroRect];
    if (self) {
        _health = 20.0f;
        _maxHealth = 20.0f;
        _food = 20;
        _armor = 0;
        self.wantsLayer = YES;
        self.translatesAutoresizingMaskIntoConstraints = NO;
        NSLayoutConstraint *hc = [self.heightAnchor constraintEqualToConstant:kTouchBarItemHeight];
        hc.priority = NSLayoutPriorityRequired;
        hc.active = YES;
        [self setContentHuggingPriority:NSLayoutPriorityRequired forOrientation:NSLayoutConstraintOrientationHorizontal];
        [self setContentCompressionResistancePriority:NSLayoutPriorityDefaultHigh forOrientation:NSLayoutConstraintOrientationHorizontal];
        [self setContentHuggingPriority:NSLayoutPriorityRequired forOrientation:NSLayoutConstraintOrientationVertical];
        [self setContentCompressionResistancePriority:NSLayoutPriorityRequired forOrientation:NSLayoutConstraintOrientationVertical];
    }
    return self;
}

- (BOOL)isFlipped {
    return YES;
}

- (NSEdgeInsets)alignmentRectInsets {
    return NSEdgeInsetsZero;
}

- (NSSize)intrinsicContentSize {
    NSDictionary *textAttrs = @{
        NSFontAttributeName: [NSFont monospacedDigitSystemFontOfSize:11.5 weight:NSFontWeightBold]
    };
    BOOL showHp = (self.health >= 0.0f);
    BOOL showFood = (self.food >= 0);
    BOOL showArmor = (self.armor > 0);
    if (!showHp && !showFood && !showArmor) {
        CGFloat hw = [@"HUD" sizeWithAttributes:textAttrs].width + 20.0;
        return NSMakeSize(ceil(hw), kTouchBarItemHeight);
    }
    CGFloat w = 10.0;
    int segments = 0;
    if (showHp) {
        NSString *hpStr = [NSString stringWithFormat:@"%.0f", self.health];
        w += 15.0 + 5.0 + [hpStr sizeWithAttributes:textAttrs].width;
        segments++;
    }
    if (showFood) {
        if (segments > 0) w += 10.0;
        NSString *foodStr = [NSString stringWithFormat:@"%d", self.food];
        w += 15.0 + 5.0 + [foodStr sizeWithAttributes:textAttrs].width;
        segments++;
    }
    if (showArmor) {
        if (segments > 0) w += 10.0;
        NSString *armorStr = [NSString stringWithFormat:@"%d", self.armor];
        w += 15.0 + 5.0 + [armorStr sizeWithAttributes:textAttrs].width;
    }
    w += 10.0;
    return NSMakeSize(ceil(w), kTouchBarItemHeight);
}

- (void)drawRect:(NSRect)dirtyRect {
    NSRect bounds = self.bounds;

    // Clean rounded Minecraft HUD status capsule
    [NSGraphicsContext saveGraphicsState];
    NSBezierPath *clip = [NSBezierPath bezierPathWithRoundedRect:bounds xRadius:3.5 yRadius:3.5];
    [clip addClip];
    [[NSColor colorWithCalibratedRed:0.10 green:0.10 blue:0.12 alpha:0.96] setFill];
    NSRectFill(bounds);
    [[[NSColor whiteColor] colorWithAlphaComponent:0.10] setFill];
    fillRectOver(NSMakeRect(1.0, 1.0, MAX(0.0, bounds.size.width - 2.0), 1.0));
    [NSGraphicsContext restoreGraphicsState];

    [[NSColor colorWithCalibratedRed:0.21 green:0.21 blue:0.25 alpha:1.0] setStroke];
    NSBezierPath *border = [NSBezierPath bezierPathWithRoundedRect:NSInsetRect(bounds, 0.5, 0.5) xRadius:3.5 yRadius:3.5];
    [border setLineWidth:1.0];
    [border stroke];

    __block CGFloat curX = 10.0;
    CGFloat iconH = 15.0;
    CGFloat iconW = 15.0;
    CGFloat iconY = floor((bounds.size.height - iconH) / 2.0);
    CGContextRef ctx = [[NSGraphicsContext currentContext] CGContext];
    [[NSGraphicsContext currentContext] setImageInterpolation:NSImageInterpolationNone];

    void (^drawIcon)(NSImage *) = ^(NSImage *img) {
        if (!img) return;
        CGContextSaveGState(ctx);
        CGContextTranslateCTM(ctx, curX, iconY + iconH);
        CGContextScaleCTM(ctx, 1.0, -1.0);
        [img drawInRect:NSMakeRect(0, 0, iconW, iconH)
               fromRect:NSZeroRect
              operation:NSCompositingOperationSourceOver
               fraction:1.0];
        CGContextRestoreGState(ctx);
    };

    void (^drawVal)(NSString *, NSColor *) = ^(NSString *val, NSColor *col) {
        NSDictionary *textAttrs = @{
            NSFontAttributeName: [NSFont monospacedDigitSystemFontOfSize:11.5 weight:NSFontWeightBold],
            NSForegroundColorAttributeName: col
        };
        NSDictionary *shadowAttrs = @{
            NSFontAttributeName: [NSFont monospacedDigitSystemFontOfSize:11.5 weight:NSFontWeightBold],
            NSForegroundColorAttributeName: [NSColor colorWithCalibratedWhite:0.06 alpha:1.0]
        };
        NSSize sz = [val sizeWithAttributes:textAttrs];
        CGFloat textY = floor((bounds.size.height - sz.height) / 2.0);
        [val drawAtPoint:NSMakePoint(curX + 1, textY + 1) withAttributes:shadowAttrs];
        [val drawAtPoint:NSMakePoint(curX, textY) withAttributes:textAttrs];
        curX += sz.width;
    };

    void (^drawDivider)(void) = ^{
        [[[NSColor whiteColor] colorWithAlphaComponent:0.12] setFill];
        fillRectOver(NSMakeRect(curX + 4.5, 7.0, 1.0, MAX(0.0, bounds.size.height - 14.0)));
        curX += 10.0;
    };

    BOOL showHp = (self.health >= 0.0f);
    BOOL showFood = (self.food >= 0);
    BOOL showArmor = (self.armor > 0);
    if (!showHp && !showFood && !showArmor) {
        drawVal(@"HUD", [NSColor colorWithCalibratedWhite:0.75 alpha:1.0]);
        return;
    }

    __block BOOL drewAny = NO;
    // 1. Heart
    if (showHp) {
        drawIcon(s_heartImg);
        curX += iconW + 5.0;
        NSColor *hpCol = (self.health <= 6.0f) ? [NSColor colorWithCalibratedRed:1.0 green:0.44 blue:0.44 alpha:1.0] : [NSColor whiteColor];
        drawVal([NSString stringWithFormat:@"%.0f", self.health], hpCol);
        drewAny = YES;
    }

    // 2. Food
    if (showFood) {
        if (drewAny) drawDivider();
        drawIcon(s_foodImg);
        curX += iconW + 5.0;
        NSColor *foodCol = (self.food <= 6) ? [NSColor colorWithCalibratedRed:1.0 green:0.76 blue:0.36 alpha:1.0] : [NSColor whiteColor];
        drawVal([NSString stringWithFormat:@"%d", self.food], foodCol);
        drewAny = YES;
    }

    // 3. Armor (if > 0)
    if (showArmor) {
        if (drewAny) drawDivider();
        drawIcon(s_armorImg);
        curX += iconW + 5.0;
        drawVal([NSString stringWithFormat:@"%d", self.armor], [NSColor colorWithCalibratedRed:0.86 green:0.90 blue:0.97 alpha:1.0]);
    }
}

@end

// -------------------------------------------------------------
// Live Activity Button Definition & Full-Bar Banner View
// -------------------------------------------------------------
@interface LiveActivityButtonDef : NSObject
@property (nonatomic, copy) NSString *btnId;
@property (nonatomic, copy) NSString *label;
@property (nonatomic, strong) NSColor *bgColor;
@property (nonatomic, strong) NSImage *icon;
@end

@implementation LiveActivityButtonDef
@end

@interface MinecraftLiveActivityView : NSView
@property (nonatomic, copy) NSString *activityId;
@property (nonatomic, copy) NSString *titleText;
@property (nonatomic, copy) NSString *subtitleText;
@property (nonatomic, strong) NSColor *titleColor;
@property (nonatomic, strong) NSColor *subtitleColor;
@property (nonatomic, strong) NSColor *bgColor;
@property (nonatomic, strong) NSColor *flashColor;
@property (nonatomic, assign) int flashCount;
@property (nonatomic, assign) BOOL dismissible;
@property (nonatomic, assign) BOOL minimizable;
@property (nonatomic, assign) float progress;
@property (nonatomic, assign) int progressStyle;
@property (nonatomic, strong) NSColor *progressColor;
@property (nonatomic, strong) NSImage *icon;
@property (nonatomic, strong) NSMutableArray<MinecraftButton*> *actionButtons;
@property (nonatomic, strong) MinecraftButton *dismissBtn;
@property (nonatomic, strong) MinecraftButton *minimizeBtn;
@property (nonatomic, assign) NSTimeInterval animStartTime;
@property (nonatomic, strong) NSTimer *flashTimer;
@property (nonatomic, strong) NSLayoutConstraint *targetWidthConstraint;
@property (nonatomic, copy) void (^onDismissCallback)(void);
@property (nonatomic, copy) void (^onMinimizeCallback)(void);
@property (nonatomic, copy) void (^onActionCallback)(int index, NSString *btnId);
@end

@implementation MinecraftLiveActivityView

- (instancetype)initWithFrame:(NSRect)frame {
    self = [super initWithFrame:frame];
    if (self) {
        _actionButtons = [NSMutableArray array];
        _bgColor = [NSColor colorWithCalibratedRed:0.14 green:0.14 blue:0.14 alpha:1.0];
        _flashColor = [NSColor colorWithCalibratedRed:1.0 green:0.75 blue:0.0 alpha:1.0];
        _titleColor = [NSColor colorWithCalibratedRed:1.0 green:0.84 blue:0.0 alpha:1.0];
        _subtitleColor = [NSColor whiteColor];
        _progress = -1.0f;
        _progressStyle = 0;
        self.wantsLayer = YES;

        NSLayoutConstraint *hc = [self.heightAnchor constraintEqualToConstant:30];
        hc.active = YES;
        NSLayoutConstraint *minWc = [self.widthAnchor constraintGreaterThanOrEqualToConstant:200.0];
        minWc.priority = NSLayoutPriorityDefaultHigh;
        minWc.active = YES;
        self.targetWidthConstraint = [self.widthAnchor constraintEqualToConstant:600.0];
        self.targetWidthConstraint.priority = NSLayoutPriorityDefaultLow;
        self.targetWidthConstraint.active = YES;
        [self setContentHuggingPriority:NSLayoutPriorityDefaultLow forOrientation:NSLayoutConstraintOrientationHorizontal];
        [self setContentCompressionResistancePriority:NSLayoutPriorityDefaultLow forOrientation:NSLayoutConstraintOrientationHorizontal];
    }
    return self;
}

- (void)dealloc {
    [self stopFlashAnimation];
}

- (BOOL)isFlipped {
    return YES;
}

- (NSSize)intrinsicContentSize {
    return NSMakeSize(NSViewNoIntrinsicMetric, 30.0);
}

- (void)syncWidthWithTouchBarContainer {
    if (!self.targetWidthConstraint) return;
    NSView *contentView = self.window ? self.window.contentView : nil;
    CGFloat contentW = contentView ? contentView.bounds.size.width : 0.0;
    CGFloat detectedW = 0.0;

    NSView *ancestor = self.superview;
    while (ancestor && ancestor != contentView) {
        NSString *clsName = NSStringFromClass([ancestor class]);
        CGFloat aw = ancestor.bounds.size.width;
        if (aw >= 200.0 && aw <= 1085.0) {
            if ([clsName containsString:@"TouchBarView"]) {
                detectedW = aw;
                break;
            }
            if (detectedW <= 0.0 && (contentW <= 0.0 || aw < contentW - 1.0)) {
                detectedW = aw;
            }
        }
        ancestor = ancestor.superview;
    }

    if (detectedW >= 200.0 && detectedW <= 1085.0 && fabs(self.targetWidthConstraint.constant - detectedW) > 1.0) {
        self.targetWidthConstraint.constant = detectedW;
    }
}

- (void)layoutLiveSubviews {
    [self syncWidthWithTouchBarContainer];

    CGFloat effectiveW = self.bounds.size.width;
    if (effectiveW < 10.0) {
        effectiveW = self.targetWidthConstraint ? self.targetWidthConstraint.constant : 600.0;
    }
    NSRect vis = self.visibleRect;
    if (!NSIsEmptyRect(vis) && vis.size.width > 80.0 && NSMaxX(vis) < effectiveW) {
        effectiveW = NSMaxX(vis);
    }

    CGFloat h = self.bounds.size.height > 1.0 ? self.bounds.size.height : 30.0;
    CGFloat btnY = 2.0;
    CGFloat btnH = MAX(20.0, h - 4.0);
    CGFloat leftX = 4.0;

    if (self.dismissBtn) {
        self.dismissBtn.frame = NSMakeRect(leftX, btnY, 28.0, btnH);
        [self.dismissBtn setNeedsDisplay:YES];
        leftX += 32.0;
    }
    if (self.minimizeBtn) {
        self.minimizeBtn.frame = NSMakeRect(leftX, btnY, 28.0, btnH);
        [self.minimizeBtn setNeedsDisplay:YES];
        leftX += 32.0;
    }
    CGFloat minRightX = leftX + 2.0;

    CGFloat rightX = effectiveW - 4.0;
    for (MinecraftButton *btn in [self.actionButtons reverseObjectEnumerator]) {
        NSSize sz = [btn intrinsicContentSize];
        CGFloat bw = (btn.title.length == 0 && btn.icon != nil) ? 34.0 : MAX(ceil(sz.width), 46.0);
        if (rightX - bw < minRightX) {
            bw = MAX(0.0, rightX - minRightX);
        }
        rightX -= bw;
        btn.frame = NSMakeRect(rightX, btnY, bw, btnH);
        [btn setNeedsDisplay:YES];
        rightX -= 4.0;
    }
}

- (void)stopFlashAnimation {
    if (self.flashTimer) {
        [self.flashTimer invalidate];
        self.flashTimer = nil;
    }
}

- (void)updateWithActivityId:(NSString *)activityId
                       title:(NSString *)title
                    subtitle:(NSString *)subtitle
                  titleColor:(NSColor *)titleColor
               subtitleColor:(NSColor *)subtitleColor
                     bgColor:(NSColor *)bgColor
                  flashColor:(NSColor *)flashColor
                  flashCount:(int)flashCount
                 dismissible:(BOOL)dismissible
                 minimizable:(BOOL)minimizable
                    progress:(float)progress
               progressStyle:(int)progressStyle
               progressColor:(NSColor *)progressColor
                        icon:(NSImage *)icon
                     buttons:(NSArray<LiveActivityButtonDef*> *)buttonDefs {
    [self stopFlashAnimation];

    self.activityId = activityId ?: @"";
    self.titleText = title ?: @"";
    self.subtitleText = subtitle ?: @"";
    self.titleColor = titleColor ?: [NSColor colorWithCalibratedRed:1.0 green:0.84 blue:0.0 alpha:1.0];
    self.subtitleColor = subtitleColor ?: [NSColor whiteColor];
    self.bgColor = bgColor ?: [NSColor colorWithCalibratedRed:0.14 green:0.14 blue:0.14 alpha:1.0];
    self.flashColor = flashColor ?: [NSColor colorWithCalibratedRed:1.0 green:0.75 blue:0.0 alpha:1.0];
    self.flashCount = MAX(0, flashCount);
    self.dismissible = dismissible;
    self.minimizable = minimizable;
    self.progress = progress;
    self.progressStyle = progressStyle;
    self.progressColor = progressColor ?: self.titleColor;
    self.icon = icon;

    if (self.dismissBtn) {
        [self.dismissBtn removeFromSuperview];
        self.dismissBtn = nil;
    }
    if (self.minimizeBtn) {
        [self.minimizeBtn removeFromSuperview];
        self.minimizeBtn = nil;
    }
    for (MinecraftButton *b in self.actionButtons) {
        [b removeFromSuperview];
    }
    [self.actionButtons removeAllObjects];

    __weak typeof(self) weakSelf = self;

    if (self.dismissible) {
        MinecraftButton *xBtn = [[MinecraftButton alloc] initWithTitle:@"✕"];
        xBtn.heightConstraint.active = NO;
        xBtn.autoresizingMask = NSViewNotSizable;
        xBtn.minButtonWidth = 26.0;
        xBtn.customBgColor = [NSColor colorWithCalibratedRed:0.42 green:0.11 blue:0.11 alpha:1.0];
        xBtn.onClick = ^{
            if (weakSelf.onDismissCallback) {
                weakSelf.onDismissCallback();
            }
        };
        self.dismissBtn = xBtn;
        [self addSubview:xBtn];
    }

    if (self.minimizable) {
        MinecraftButton *mBtn = [[MinecraftButton alloc] initWithTitle:@"▾"];
        mBtn.heightConstraint.active = NO;
        mBtn.autoresizingMask = NSViewNotSizable;
        mBtn.minButtonWidth = 26.0;
        mBtn.customBgColor = [NSColor colorWithCalibratedRed:0.22 green:0.23 blue:0.28 alpha:1.0];
        mBtn.onClick = ^{
            if (weakSelf.onMinimizeCallback) {
                weakSelf.onMinimizeCallback();
            }
        };
        self.minimizeBtn = mBtn;
        [self addSubview:mBtn];
    }

    for (NSUInteger i = 0; i < buttonDefs.count; i++) {
        LiveActivityButtonDef *def = buttonDefs[i];
        MinecraftButton *btn = [[MinecraftButton alloc] initWithTitle:def.label ?: @""];
        btn.heightConstraint.active = NO;
        btn.autoresizingMask = NSViewNotSizable;
        BOOL iconOnly = ((def.label == nil || def.label.length == 0) && def.icon != nil);
        btn.minButtonWidth = iconOnly ? 34.0 : 42.0;
        btn.icon = def.icon;
        btn.customBgColor = def.bgColor;
        NSInteger idx = (NSInteger)i;
        NSString *bId = [def.btnId copy];
        btn.onClick = ^{
            if (weakSelf.onActionCallback) {
                weakSelf.onActionCallback((int)idx, bId ?: @"");
            }
        };
        [self.actionButtons addObject:btn];
        [self addSubview:btn];
    }

    self.animStartTime = [NSDate timeIntervalSinceReferenceDate];
    if (self.flashCount > 0) {
        self.flashTimer = [NSTimer scheduledTimerWithTimeInterval:(1.0 / 60.0) repeats:YES block:^(NSTimer * _Nonnull timer) {
            __strong typeof(weakSelf) strongSelf = weakSelf;
            if (!strongSelf) {
                [timer invalidate];
                return;
            }
            NSTimeInterval elapsed = [NSDate timeIntervalSinceReferenceDate] - strongSelf.animStartTime;
            if (elapsed >= strongSelf.flashCount * 1.1) {
                [strongSelf stopFlashAnimation];
            }
            [strongSelf setNeedsDisplay:YES];
        }];
    }

    [self layoutLiveSubviews];
    [self setNeedsLayout:YES];
    [self setNeedsDisplay:YES];
}

- (void)setFrameSize:(NSSize)newSize {
    [super setFrameSize:newSize];
    [self layoutLiveSubviews];
    [self setNeedsDisplay:YES];
}

- (void)viewDidMoveToSuperview {
    [super viewDidMoveToSuperview];
    [self layoutLiveSubviews];
    __weak typeof(self) weakSelf = self;
    dispatch_async(dispatch_get_main_queue(), ^{
        [weakSelf layoutLiveSubviews];
        [weakSelf setNeedsDisplay:YES];
    });
}

- (void)viewDidMoveToWindow {
    [super viewDidMoveToWindow];
    [self layoutLiveSubviews];
    __weak typeof(self) weakSelf = self;
    dispatch_async(dispatch_get_main_queue(), ^{
        [weakSelf layoutLiveSubviews];
        [weakSelf setNeedsDisplay:YES];
    });
}

- (void)layout {
    [super layout];
    [self layoutLiveSubviews];
}

- (void)drawRect:(NSRect)dirtyRect {
    NSRect bounds = self.bounds;
    NSTimeInterval elapsed = [NSDate timeIntervalSinceReferenceDate] - self.animStartTime;
    double cycleDur = 1.1;
    double totalShineDur = self.flashCount * cycleDur;

    BOOL hasShine = (self.flashCount > 0 && elapsed >= 0 && elapsed < totalShineDur);
    double phase = hasShine ? (fmod(elapsed, cycleDur) / cycleDur) : 0.0;

    // 1. Frameless rounded dark Minecraft OLED banner
    [NSGraphicsContext saveGraphicsState];
    NSBezierPath *bannerClip = [NSBezierPath bezierPathWithRoundedRect:bounds xRadius:4.0 yRadius:4.0];
    [bannerClip addClip];
    [self.bgColor setFill];
    NSRectFill(bounds);
    [[[NSColor whiteColor] colorWithAlphaComponent:0.08] setFill];
    fillRectOver(NSMakeRect(0, 0, bounds.size.width, 1.0));
    [NSGraphicsContext restoreGraphicsState];

    CGFloat effectiveW = bounds.size.width;
    NSRect vis = self.visibleRect;
    if (!NSIsEmptyRect(vis) && vis.size.width > 80.0 && NSMaxX(vis) < effectiveW) {
        effectiveW = NSMaxX(vis);
    }

    CGFloat contentLeftX = 10.0;
    if (self.dismissBtn) contentLeftX += 32.0;
    if (self.minimizeBtn) contentLeftX += 32.0;
    CGFloat contentRightX = effectiveW - 10.0;
    for (MinecraftButton *btn in self.actionButtons) {
        if (!btn.isHidden) {
            contentRightX = MIN(contentRightX, btn.frame.origin.x - 10.0);
        }
    }

    // 2. Left Icon (20x20 upright via CTM flip, crisp dark frame for player heads)
    if (self.icon) {
        CGFloat iconSize = 20.0;
        CGFloat iconY = floor((bounds.size.height - iconSize) / 2.0);
        [[[NSColor blackColor] colorWithAlphaComponent:0.55] setFill];
        fillRectOver(NSMakeRect(contentLeftX - 1.0, iconY - 1.0, iconSize + 2.0, iconSize + 2.0));
        CGContextRef ctx = [[NSGraphicsContext currentContext] CGContext];
        CGContextSaveGState(ctx);
        [[NSGraphicsContext currentContext] setImageInterpolation:NSImageInterpolationNone];
        CGContextTranslateCTM(ctx, contentLeftX, iconY + iconSize);
        CGContextScaleCTM(ctx, 1.0, -1.0);
        [self.icon drawInRect:NSMakeRect(0, 0, iconSize, iconSize)
                     fromRect:NSZeroRect
                    operation:NSCompositingOperationSourceOver
                     fraction:1.0];
        CGContextRestoreGState(ctx);
        contentLeftX += iconSize + 9.0;
    }

    // 3. Text labels (title + optional subtitle)
    CGFloat textWidth = MAX(0.0, contentRightX - contentLeftX);
    if (textWidth > 10.0) {
        NSMutableParagraphStyle *pStyle = [[NSMutableParagraphStyle alloc] init];
        pStyle.lineBreakMode = NSLineBreakByTruncatingTail;

        NSColor *shadowCol = [NSColor colorWithCalibratedWhite:0.05 alpha:0.95];

        if (self.subtitleText.length > 0) {
            NSDictionary *titleAttrs = @{
                NSFontAttributeName: [NSFont boldSystemFontOfSize:11],
                NSForegroundColorAttributeName: self.titleColor,
                NSParagraphStyleAttributeName: pStyle
            };
            NSDictionary *titleShadowAttrs = @{
                NSFontAttributeName: [NSFont boldSystemFontOfSize:11],
                NSForegroundColorAttributeName: shadowCol,
                NSParagraphStyleAttributeName: pStyle
            };
            NSDictionary *subAttrs = @{
                NSFontAttributeName: [NSFont systemFontOfSize:9.5],
                NSForegroundColorAttributeName: self.subtitleColor,
                NSParagraphStyleAttributeName: pStyle
            };
            NSDictionary *subShadowAttrs = @{
                NSFontAttributeName: [NSFont systemFontOfSize:9.5],
                NSForegroundColorAttributeName: shadowCol,
                NSParagraphStyleAttributeName: pStyle
            };

            [self.titleText drawInRect:NSMakeRect(contentLeftX + 1, 3.0, textWidth, 14) withAttributes:titleShadowAttrs];
            [self.titleText drawInRect:NSMakeRect(contentLeftX, 2.0, textWidth, 14) withAttributes:titleAttrs];

            [self.subtitleText drawInRect:NSMakeRect(contentLeftX + 1, 16.5, textWidth, 12) withAttributes:subShadowAttrs];
            [self.subtitleText drawInRect:NSMakeRect(contentLeftX, 15.5, textWidth, 12) withAttributes:subAttrs];
        } else if (self.titleText.length > 0) {
            NSDictionary *titleAttrs = @{
                NSFontAttributeName: [NSFont boldSystemFontOfSize:12],
                NSForegroundColorAttributeName: self.titleColor,
                NSParagraphStyleAttributeName: pStyle
            };
            NSDictionary *titleShadowAttrs = @{
                NSFontAttributeName: [NSFont boldSystemFontOfSize:12],
                NSForegroundColorAttributeName: shadowCol,
                NSParagraphStyleAttributeName: pStyle
            };
            [self.titleText drawInRect:NSMakeRect(contentLeftX + 1, 8.0, textWidth, 16) withAttributes:titleShadowAttrs];
            [self.titleText drawInRect:NSMakeRect(contentLeftX, 7.0, textWidth, 16) withAttributes:titleAttrs];
        }
    }

    // 4. Optional slim progress bar along bottom edge of expanded Live Activity
    if (self.progress >= 0.0f && self.progressStyle != 0) {
        CGFloat p = MAX(0.0f, MIN(1.0f, self.progress));
        [[[NSColor blackColor] colorWithAlphaComponent:0.45] setFill];
        fillRectOver(NSMakeRect(0, bounds.size.height - 2.5, effectiveW, 2.5));
        if (p > 0.005f) {
            [(self.progressColor ?: self.titleColor) setFill];
            fillRectOver(NSMakeRect(0, bounds.size.height - 2.5, effectiveW * p, 2.5));
        }
    }

    // 5. Shiny specular sweep animation rendered ABOVE the icon and text
    if (hasShine) {
        double activeT = phase / 0.72;
        if (activeT >= 0.0 && activeT <= 1.0) {
            CGFloat sweepX = (CGFloat)(activeT * (bounds.size.width + 160.0) - 80.0);
            CGFloat slant = 24.0;

            [NSGraphicsContext saveGraphicsState];
            [NSBezierPath clipRect:bounds];

            // Outer soft glow sheen (width 56)
            NSBezierPath *auraPath = [NSBezierPath bezierPath];
            [auraPath moveToPoint:NSMakePoint(sweepX - 18.0, 0)];
            [auraPath lineToPoint:NSMakePoint(sweepX + 38.0, 0)];
            [auraPath lineToPoint:NSMakePoint(sweepX + 38.0 - slant, bounds.size.height)];
            [auraPath lineToPoint:NSMakePoint(sweepX - 18.0 - slant, bounds.size.height)];
            [auraPath closePath];
            [[self.flashColor colorWithAlphaComponent:0.18] setFill];
            [auraPath fill];

            // Core bright white reflection band (width 18)
            NSBezierPath *corePath = [NSBezierPath bezierPath];
            [corePath moveToPoint:NSMakePoint(sweepX, 0)];
            [corePath lineToPoint:NSMakePoint(sweepX + 18.0, 0)];
            [corePath lineToPoint:NSMakePoint(sweepX + 18.0 - slant, bounds.size.height)];
            [corePath lineToPoint:NSMakePoint(sweepX - slant, bounds.size.height)];
            [corePath closePath];
            [[[NSColor whiteColor] colorWithAlphaComponent:0.42] setFill];
            [corePath fill];

            // Trailing secondary thin reflection line (width 6)
            NSBezierPath *trailPath = [NSBezierPath bezierPath];
            [trailPath moveToPoint:NSMakePoint(sweepX - 24.0, 0)];
            [trailPath lineToPoint:NSMakePoint(sweepX - 18.0, 0)];
            [trailPath lineToPoint:NSMakePoint(sweepX - 18.0 - slant, bounds.size.height)];
            [trailPath lineToPoint:NSMakePoint(sweepX - 24.0 - slant, bounds.size.height)];
            [trailPath closePath];
            [[[NSColor whiteColor] colorWithAlphaComponent:0.24] setFill];
            [trailPath fill];

            // Crisp specular glint pixels along the sweep
            [[[NSColor whiteColor] colorWithAlphaComponent:0.85] setFill];
            fillRectOver(NSMakeRect(sweepX + 6.0, 4.0, 2.0, 2.0));
            fillRectOver(NSMakeRect(sweepX - 7.0, 21.0, 2.0, 2.0));

            [NSGraphicsContext restoreGraphicsState];
        }
    }
}

@end

// -------------------------------------------------------------
// Minimized Live Activity Pill (Apple Live Activity style)
// -------------------------------------------------------------
@interface MinimizedActivityDef : NSObject
@property (nonatomic, copy) NSString *activityId;
@property (nonatomic, copy) NSString *compactLabel;
@property (nonatomic, strong) NSColor *bgColor;
@property (nonatomic, strong) NSColor *accentColor;
@property (nonatomic, assign) float progress;
@property (nonatomic, assign) int progressStyle;
@property (nonatomic, strong) NSColor *progressColor;
@property (nonatomic, strong) NSImage *icon;
@end

@implementation MinimizedActivityDef
@end

@interface MinecraftMinimizedActivityPill : NSButton
@property (nonatomic, copy) NSString *activityId;
@property (nonatomic, copy) NSString *compactLabel;
@property (nonatomic, strong) NSColor *bgColor;
@property (nonatomic, strong) NSColor *accentColor;
@property (nonatomic, assign) float progress;
@property (nonatomic, assign) int progressStyle;
@property (nonatomic, strong) NSColor *progressColor;
@property (nonatomic, strong) NSImage *icon;
@property (nonatomic, copy) void (^onExpand)(NSString *activityId);
@property (nonatomic, assign) NSTimeInterval lastClickTime;
@end

@implementation MinecraftMinimizedActivityPill

- (instancetype)initWithDef:(MinimizedActivityDef *)def {
    self = [super initWithFrame:NSZeroRect];
    if (self) {
        self.title = @"";
        self.bezelStyle = NSBezelStyleShadowlessSquare;
        self.imagePosition = NSNoImage;
        self.bordered = NO;
        self.buttonType = NSButtonTypeMomentaryPushIn;
        self.target = self;
        self.action = @selector(onPillAction:);
        self.wantsLayer = YES;
        _activityId = [def.activityId copy] ?: @"";
        _compactLabel = [def.compactLabel copy] ?: @"";
        _bgColor = def.bgColor ?: [NSColor colorWithCalibratedRed:0.12 green:0.12 blue:0.15 alpha:0.98];
        _accentColor = def.accentColor ?: [NSColor colorWithCalibratedRed:0.35 green:0.88 blue:1.0 alpha:1.0];
        _progress = def.progress;
        _progressStyle = def.progressStyle;
        _progressColor = def.progressColor ?: _accentColor;
        _icon = def.icon;
        NSLayoutConstraint *hc = [self.heightAnchor constraintEqualToConstant:kTouchBarItemHeight];
        hc.priority = NSLayoutPriorityRequired;
        hc.active = YES;
        [self setContentHuggingPriority:NSLayoutPriorityRequired forOrientation:NSLayoutConstraintOrientationHorizontal];
        [self setContentCompressionResistancePriority:NSLayoutPriorityRequired forOrientation:NSLayoutConstraintOrientationHorizontal];
        [self setContentHuggingPriority:NSLayoutPriorityRequired forOrientation:NSLayoutConstraintOrientationVertical];
        [self setContentCompressionResistancePriority:NSLayoutPriorityRequired forOrientation:NSLayoutConstraintOrientationVertical];
    }
    return self;
}

- (BOOL)isFlipped {
    return YES;
}

- (NSEdgeInsets)alignmentRectInsets {
    return NSEdgeInsetsZero;
}

- (void)onPillAction:(id)sender {
    NSTimeInterval now = [NSDate timeIntervalSinceReferenceDate];
    if (now - self.lastClickTime < 0.25) return;
    self.lastClickTime = now;
    if (self.onExpand) {
        self.onExpand(self.activityId);
    }
}

- (NSSize)intrinsicContentSize {
    CGFloat w = 7.0;
    if (self.icon) w += 18.0;
    if (self.compactLabel.length > 0) {
        NSDictionary *attrs = @{ NSFontAttributeName: [NSFont monospacedDigitSystemFontOfSize:10.5 weight:NSFontWeightBold] };
        NSSize ts = [self.compactLabel sizeWithAttributes:attrs];
        w += (self.icon ? 5.0 : 0.0) + ceil(ts.width);
    }
    if (self.progress >= 0.0f && self.progressStyle != 0) {
        CGFloat pw = (self.progressStyle == 1) ? 15.0 : 24.0;
        w += ((self.icon || self.compactLabel.length > 0) ? 6.0 : 0.0) + pw;
    }
    w += 7.0;
    return NSMakeSize(MAX(30.0, w), kTouchBarItemHeight);
}

- (void)drawRect:(NSRect)dirtyRect {
    NSRect bounds = self.bounds;
    BOOL isDown = [self.cell isHighlighted];

    NSColor *fill = isDown ? lerpColor(self.bgColor, [NSColor whiteColor], 0.14) : self.bgColor;
    [NSGraphicsContext saveGraphicsState];
    NSBezierPath *clip = [NSBezierPath bezierPathWithRoundedRect:bounds xRadius:4.0 yRadius:4.0];
    [clip addClip];
    [fill setFill];
    NSRectFill(bounds);
    [[[NSColor whiteColor] colorWithAlphaComponent:0.10] setFill];
    fillRectOver(NSMakeRect(1.0, 1.0, MAX(0.0, bounds.size.width - 2.0), 1.0));
    [NSGraphicsContext restoreGraphicsState];

    [[self.accentColor colorWithAlphaComponent:0.50] setStroke];
    NSBezierPath *rim = [NSBezierPath bezierPathWithRoundedRect:NSInsetRect(bounds, 0.5, 0.5) xRadius:4.0 yRadius:4.0];
    [rim setLineWidth:1.0];
    [rim stroke];

    CGFloat curX = 7.0;
    if (self.icon) {
        CGFloat isz = 18.0;
        CGFloat iy = floor((bounds.size.height - isz) / 2.0);
        CGContextRef ctx = [[NSGraphicsContext currentContext] CGContext];
        CGContextSaveGState(ctx);
        [[NSGraphicsContext currentContext] setImageInterpolation:NSImageInterpolationNone];
        CGContextTranslateCTM(ctx, curX, iy + isz);
        CGContextScaleCTM(ctx, 1.0, -1.0);
        [self.icon drawInRect:NSMakeRect(0, 0, isz, isz)
                     fromRect:NSZeroRect
                    operation:NSCompositingOperationSourceOver
                     fraction:1.0];
        CGContextRestoreGState(ctx);
        curX += isz;
    }

    if (self.compactLabel.length > 0) {
        if (self.icon) curX += 5.0;
        NSDictionary *attrs = @{
            NSFontAttributeName: [NSFont monospacedDigitSystemFontOfSize:10.5 weight:NSFontWeightBold],
            NSForegroundColorAttributeName: [NSColor whiteColor]
        };
        NSSize ts = [self.compactLabel sizeWithAttributes:attrs];
        CGFloat ty = floor((bounds.size.height - ts.height) / 2.0);
        [self.compactLabel drawAtPoint:NSMakePoint(curX, ty) withAttributes:attrs];
        curX += ceil(ts.width);
    }

    if (self.progress >= 0.0f && self.progressStyle != 0) {
        if (self.icon || self.compactLabel.length > 0) curX += 6.0;
        CGFloat pw = (self.progressStyle == 1) ? 15.0 : 24.0;
        CGFloat ph = (self.progressStyle == 1) ? 15.0 : 6.0;
        NSRect pRect = NSMakeRect(curX, floor((bounds.size.height - ph) / 2.0), pw, ph);
        drawProgressIndicator(pRect, self.progress, self.progressStyle, self.progressColor);
    }
}

@end

// -------------------------------------------------------------
// Scrollable Main Touch Bar + Reserved Right-Hand Live Activity Tray
// -------------------------------------------------------------
@interface MinecraftFlippedView : NSView
@end

@implementation MinecraftFlippedView
- (BOOL)isFlipped {
    return YES;
}
@end

@interface MinecraftTouchBarWorkspaceView : NSView
@property (nonatomic, strong) NSScrollView *scrollView;
@property (nonatomic, strong) MinecraftFlippedView *scrollDocumentView;
@property (nonatomic, strong) NSStackView *mainStack;
@property (nonatomic, strong) NSView *trayDivider;
@property (nonatomic, strong) NSStackView *minimizedTray;
@property (nonatomic, strong) NSLayoutConstraint *targetWidthConstraint;
@property (nonatomic, assign) int alignmentMode; // 0 = left, 1 = center
@end

@implementation MinecraftTouchBarWorkspaceView

- (instancetype)initWithMainStack:(NSStackView *)mainStack {
    self = [super initWithFrame:NSMakeRect(0, 0, 600, 30)];
    if (self) {
        self.wantsLayer = YES;
        _mainStack = mainStack;
        _mainStack.translatesAutoresizingMaskIntoConstraints = YES;

        _scrollDocumentView = [[MinecraftFlippedView alloc] initWithFrame:NSMakeRect(0, 0, 600, kTouchBarItemHeight)];
        [_scrollDocumentView addSubview:_mainStack];

        _scrollView = [[NSScrollView alloc] initWithFrame:NSMakeRect(0, 0, 600, kTouchBarItemHeight)];
        _scrollView.drawsBackground = NO;
        _scrollView.backgroundColor = [NSColor clearColor];
        _scrollView.borderType = NSNoBorder;
        _scrollView.hasHorizontalScroller = NO;
        _scrollView.hasVerticalScroller = NO;
        _scrollView.autohidesScrollers = YES;
        _scrollView.horizontalScrollElasticity = NSScrollElasticityAllowed;
        _scrollView.verticalScrollElasticity = NSScrollElasticityNone;
        _scrollView.documentView = _scrollDocumentView;
        [self addSubview:_scrollView];

        _trayDivider = [[NSView alloc] initWithFrame:NSZeroRect];
        _trayDivider.wantsLayer = YES;
        _trayDivider.layer.backgroundColor = [[NSColor colorWithCalibratedWhite:1.0 alpha:0.16] CGColor];
        _trayDivider.hidden = YES;
        [self addSubview:_trayDivider];

        _minimizedTray = [[NSStackView alloc] init];
        _minimizedTray.orientation = NSUserInterfaceLayoutOrientationHorizontal;
        _minimizedTray.alignment = NSLayoutAttributeCenterY;
        _minimizedTray.spacing = 4.0;
        _minimizedTray.edgeInsets = NSEdgeInsetsMake(0, 0, 0, 0);
        _minimizedTray.hidden = YES;
        [self addSubview:_minimizedTray];

        [self.heightAnchor constraintEqualToConstant:30.0].active = YES;
        NSLayoutConstraint *minWc = [self.widthAnchor constraintGreaterThanOrEqualToConstant:200.0];
        minWc.priority = NSLayoutPriorityDefaultHigh;
        minWc.active = YES;
        _targetWidthConstraint = [self.widthAnchor constraintEqualToConstant:600.0];
        _targetWidthConstraint.priority = NSLayoutPriorityDefaultLow;
        _targetWidthConstraint.active = YES;
        [self setContentHuggingPriority:NSLayoutPriorityDefaultLow forOrientation:NSLayoutConstraintOrientationHorizontal];
        [self setContentCompressionResistancePriority:NSLayoutPriorityDefaultLow forOrientation:NSLayoutConstraintOrientationHorizontal];
    }
    return self;
}

- (BOOL)isFlipped {
    return YES;
}

- (NSSize)intrinsicContentSize {
    return NSMakeSize(NSViewNoIntrinsicMetric, 30.0);
}

- (void)syncWidthWithTouchBarContainer {
    if (!self.targetWidthConstraint) return;
    NSView *contentView = self.window ? self.window.contentView : nil;
    CGFloat contentW = contentView ? contentView.bounds.size.width : 0.0;
    CGFloat detectedW = 0.0;

    NSView *ancestor = self.superview;
    while (ancestor && ancestor != contentView) {
        NSString *clsName = NSStringFromClass([ancestor class]);
        CGFloat aw = ancestor.bounds.size.width;
        if (aw >= 200.0 && aw <= 1085.0) {
            if ([clsName containsString:@"TouchBarView"]) {
                detectedW = aw;
                break;
            }
            if (detectedW <= 0.0 && (contentW <= 0.0 || aw < contentW - 1.0)) {
                detectedW = aw;
            }
        }
        ancestor = ancestor.superview;
    }

    if (detectedW >= 200.0 && detectedW <= 1085.0 && fabs(self.targetWidthConstraint.constant - detectedW) > 1.0) {
        self.targetWidthConstraint.constant = detectedW;
    }
}

- (void)updateScrollContentSize {
    [self.mainStack layoutSubtreeIfNeeded];
    CGFloat contentW = ceil([self.mainStack fittingSize].width);
    CGFloat scrollW = self.scrollView.bounds.size.width > 1.0 ? self.scrollView.bounds.size.width : 600.0;
    CGFloat docW = MAX(contentW, scrollW);
    CGFloat h = self.scrollView.bounds.size.height > 1.0 ? self.scrollView.bounds.size.height : kTouchBarItemHeight;
    [self.scrollDocumentView setFrameSize:NSMakeSize(docW, h)];
    CGFloat stackX = (self.alignmentMode == 1 && contentW < scrollW) ? floor((scrollW - contentW) / 2.0) : 0.0;
    self.mainStack.frame = NSMakeRect(stackX, 0.0, contentW, h);
}

- (void)layoutWorkspace {
    [self syncWidthWithTouchBarContainer];

    CGFloat effectiveW = self.bounds.size.width;
    if (effectiveW < 10.0) {
        effectiveW = self.targetWidthConstraint ? self.targetWidthConstraint.constant : 600.0;
    }
    NSRect vis = self.visibleRect;
    if (!NSIsEmptyRect(vis) && vis.size.width > 80.0 && NSMaxX(vis) < effectiveW) {
        effectiveW = NSMaxX(vis);
    }
    CGFloat h = self.bounds.size.height > 1.0 ? self.bounds.size.height : 30.0;

    BOOL hasTray = (self.minimizedTray.arrangedSubviews.count > 0);
    CGFloat trayW = 0.0;
    if (hasTray) {
        [self.minimizedTray layoutSubtreeIfNeeded];
        CGFloat pillsW = ceil([self.minimizedTray fittingSize].width);
        CGFloat maxTrayW = MAX(80.0, effectiveW * 0.45);
        pillsW = MIN(pillsW, maxTrayW);
        trayW = pillsW + 12.0;
        self.trayDivider.hidden = NO;
        self.minimizedTray.hidden = NO;
        self.trayDivider.frame = NSMakeRect(effectiveW - trayW + 2.0, 4.0, 1.0, MAX(4.0, h - 8.0));
        self.minimizedTray.frame = NSMakeRect(effectiveW - pillsW - 2.0, 0.0, pillsW, h);
    } else {
        self.trayDivider.hidden = YES;
        self.minimizedTray.hidden = YES;
    }

    CGFloat mainW = MAX(60.0, effectiveW - trayW);
    self.scrollView.frame = NSMakeRect(0.0, 0.0, mainW, h);
    [self updateScrollContentSize];
}

- (void)setFrameSize:(NSSize)newSize {
    [super setFrameSize:newSize];
    [self layoutWorkspace];
}

- (void)viewDidMoveToSuperview {
    [super viewDidMoveToSuperview];
    [self layoutWorkspace];
    __weak typeof(self) weakSelf = self;
    dispatch_async(dispatch_get_main_queue(), ^{
        [weakSelf layoutWorkspace];
    });
}

- (void)viewDidMoveToWindow {
    [super viewDidMoveToWindow];
    [self layoutWorkspace];
    __weak typeof(self) weakSelf = self;
    dispatch_async(dispatch_get_main_queue(), ^{
        [weakSelf layoutWorkspace];
    });
}

- (void)layout {
    [super layout];
    [self layoutWorkspace];
}

@end

// -------------------------------------------------------------
// TouchBar Bridge Delegate
// -------------------------------------------------------------
static volatile int s_previewWindowVisible = 0;

@interface TouchBarBridgeDelegate : NSObject <NSTouchBarDelegate, NSWindowDelegate>
@property (nonatomic, assign) TouchBarCallback callback;
@property (nonatomic, strong) MinecraftTouchBarWorkspaceView *workspaceView;
@property (nonatomic, strong) NSStackView *rootContainer;
@property (nonatomic, strong) MinecraftHotbarContainerView *hotbarContainer;
@property (nonatomic, strong) MinecraftTouchBarStatsView *statsView;
@property (nonatomic, strong) MinecraftButton *perspectiveBtn;
@property (nonatomic, strong) MinecraftButton *chatBtn;
@property (nonatomic, strong) MinecraftLiveActivityView *liveActivityView;
@property (nonatomic, strong) NSMutableArray<LiveActivityButtonDef*> *pendingLiveButtons;
@property (nonatomic, strong) NSMutableArray<MinimizedActivityDef*> *pendingMinimizedActivities;
@property (nonatomic, strong) NSMutableDictionary<NSString*, CustomTouchBarButtonDef*> *customButtons;
@property (nonatomic, strong) NSMutableDictionary<NSString*, NSView*> *customButtonViews;
@property (nonatomic, strong) NSMutableArray<NSString*> *macroLabels;
@property (nonatomic, strong) NSMutableArray<NSString*> *macroCommands;

// Mirror state + Native AppKit Floating Preview Panel
@property (nonatomic, copy) NSArray<NSString*> *activeItemIds;
@property (nonatomic, strong) NSMutableArray<NSDictionary*> *hotbarSlotDefs;
@property (nonatomic, assign) float statsHealth;
@property (nonatomic, assign) float statsMaxHealth;
@property (nonatomic, assign) int statsFood;
@property (nonatomic, assign) int statsArmor;
@property (nonatomic, copy) NSString *perspectiveText;
@property (nonatomic, assign) BOOL perspectiveHideIcon;
@property (nonatomic, copy) NSString *chatLabel;
@property (nonatomic, assign) int alignmentMode;
@property (nonatomic, assign) BOOL liveActivityShowing;
@property (nonatomic, copy) NSString *liveActId;
@property (nonatomic, copy) NSString *liveTitle;
@property (nonatomic, copy) NSString *liveSubtitle;
@property (nonatomic, strong) NSColor *liveTitleColor;
@property (nonatomic, strong) NSColor *liveSubtitleColor;
@property (nonatomic, strong) NSColor *liveBgColor;
@property (nonatomic, strong) NSColor *liveFlashColor;
@property (nonatomic, assign) int liveFlashCount;
@property (nonatomic, assign) BOOL liveDismissible;
@property (nonatomic, assign) BOOL liveMinimizable;
@property (nonatomic, assign) float liveProgress;
@property (nonatomic, assign) int liveProgressStyle;
@property (nonatomic, strong) NSColor *liveProgressColor;
@property (nonatomic, strong) NSImage *liveIcon;
@property (nonatomic, copy) NSArray<LiveActivityButtonDef*> *liveButtons;

@property (nonatomic, strong) NSPanel *previewPanel;
@property (nonatomic, strong) MinecraftTouchBarWorkspaceView *previewWorkspace;
@property (nonatomic, strong) NSStackView *previewRootStack;
@property (nonatomic, strong) MinecraftHotbarContainerView *previewHotbar;
@property (nonatomic, strong) MinecraftTouchBarStatsView *previewStats;
@property (nonatomic, strong) MinecraftButton *previewPerspectiveBtn;
@property (nonatomic, strong) MinecraftButton *previewChatBtn;
@property (nonatomic, strong) MinecraftLiveActivityView *previewLiveView;
@property (nonatomic, strong) NSMutableDictionary<NSString*, NSView*> *previewCustomViews;

- (void)ensureRootContainer;
- (void)ensurePreviewPanel;
- (void)syncPreviewPanel;
- (NSView *)viewForWidgetIdentifier:(NSString *)identifier;
@end

@implementation TouchBarBridgeDelegate

- (void)ensureRootContainer {
    if (!self.rootContainer) {
        self.rootContainer = [[NSStackView alloc] init];
        self.rootContainer.orientation = NSUserInterfaceLayoutOrientationHorizontal;
        self.rootContainer.alignment = NSLayoutAttributeCenterY;
        self.rootContainer.spacing = 5.0;
        self.rootContainer.edgeInsets = NSEdgeInsetsMake(0, 2, 0, 2);
        [self.rootContainer.heightAnchor constraintEqualToConstant:30].active = YES;
        [self.rootContainer setContentHuggingPriority:NSLayoutPriorityRequired forOrientation:NSLayoutConstraintOrientationHorizontal];
    }
    if (!self.workspaceView) {
        self.workspaceView = [[MinecraftTouchBarWorkspaceView alloc] initWithMainStack:self.rootContainer];
        self.workspaceView.alignmentMode = self.alignmentMode;
    }
}

- (void)windowWillClose:(NSNotification *)notification {
    if (notification.object == self.previewPanel) {
        s_previewWindowVisible = 0;
    }
}

- (void)ensurePreviewPanel {
    if (self.previewPanel) return;

    CGFloat barW = 685.0;
    CGFloat barH = kTouchBarItemHeight;
    CGFloat padX = 12.0;
    CGFloat padY = 10.0;
    NSRect contentRect = NSMakeRect(0, 0, barW + padX * 2, barH + padY * 2);

    NSPanel *panel = [[NSPanel alloc] initWithContentRect:contentRect
                                                styleMask:(NSWindowStyleMaskTitled | NSWindowStyleMaskClosable | NSWindowStyleMaskNonactivatingPanel | NSWindowStyleMaskUtilityWindow)
                                                  backing:NSBackingStoreBuffered
                                                    defer:NO];
    panel.title = @"Touch Bar Preview";
    if (@available(macOS 10.14, *)) {
        panel.appearance = [NSAppearance appearanceNamed:NSAppearanceNameDarkAqua];
    } else {
        panel.appearance = [NSAppearance appearanceNamed:NSAppearanceNameVibrantDark];
    }
    panel.backgroundColor = [NSColor colorWithCalibratedRed:0.05 green:0.05 blue:0.06 alpha:1.0];
    panel.floatingPanel = YES;
    panel.level = NSFloatingWindowLevel;
    panel.hidesOnDeactivate = YES;
    panel.releasedWhenClosed = NO;
    panel.collectionBehavior = NSWindowCollectionBehaviorCanJoinAllSpaces | NSWindowCollectionBehaviorFullScreenAuxiliary;
    panel.delegate = self;

    NSView *housing = [[NSView alloc] initWithFrame:NSMakeRect(padX, padY, barW, barH)];
    housing.wantsLayer = YES;
    housing.layer.backgroundColor = [[NSColor blackColor] CGColor];
    housing.layer.cornerRadius = 5.0;
    housing.layer.borderWidth = 1.0;
    housing.layer.borderColor = [[NSColor colorWithCalibratedWhite:0.20 alpha:0.90] CGColor];
    [panel.contentView addSubview:housing];

    NSStackView *stack = [[NSStackView alloc] init];
    stack.orientation = NSUserInterfaceLayoutOrientationHorizontal;
    stack.alignment = NSLayoutAttributeCenterY;
    stack.spacing = 5.0;
    stack.edgeInsets = NSEdgeInsetsMake(0, 2, 0, 2);
    [stack.heightAnchor constraintEqualToConstant:kTouchBarItemHeight].active = YES;
    [stack setContentHuggingPriority:NSLayoutPriorityRequired forOrientation:NSLayoutConstraintOrientationHorizontal];
    self.previewRootStack = stack;

    MinecraftTouchBarWorkspaceView *ws = [[MinecraftTouchBarWorkspaceView alloc] initWithMainStack:stack];
    ws.frame = NSMakeRect(0, 0, barW, barH);
    ws.alignmentMode = self.alignmentMode;
    ws.targetWidthConstraint.constant = barW;
    [housing addSubview:ws];
    self.previewWorkspace = ws;

    __weak typeof(self) weakDel = self;
    MinecraftLiveActivityView *lv = [[MinecraftLiveActivityView alloc] initWithFrame:NSMakeRect(0, 0, barW, barH)];
    lv.hidden = YES;
    lv.onDismissCallback = ^{
        if (weakDel.callback) weakDel.callback(TB_ACTION_LIVE_ACTIVITY_DISMISS, 0, "");
    };
    lv.onMinimizeCallback = ^{
        if (weakDel.callback) weakDel.callback(TB_ACTION_LIVE_ACTIVITY_MINIMIZE, 0, "");
    };
    lv.onActionCallback = ^(int index, NSString *btnId) {
        if (weakDel.callback) {
            const char *cId = [btnId UTF8String];
            weakDel.callback(TB_ACTION_LIVE_ACTIVITY_BUTTON, index, cId ? cId : "");
        }
    };
    [housing addSubview:lv];
    self.previewLiveView = lv;
    self.previewPanel = panel;
}

- (NSView *)makePreviewViewForIdentifier:(NSString *)identifier {
    __weak typeof(self) weakSelf = self;
    if ([identifier isEqualToString:@"com.timi2506.touchbar.hotbar"]) {
        if (!self.previewHotbar) {
            self.previewHotbar = [[MinecraftHotbarContainerView alloc] init];
        }
        return self.previewHotbar;
    } else if ([identifier isEqualToString:@"com.timi2506.touchbar.stats"]) {
        if (!self.previewStats) {
            self.previewStats = [[MinecraftTouchBarStatsView alloc] init];
        }
        return self.previewStats;
    } else if ([identifier isEqualToString:@"com.timi2506.touchbar.perspective"]) {
        if (!self.previewPerspectiveBtn) {
            self.previewPerspectiveBtn = [[MinecraftButton alloc] initWithTitle:self.perspectiveText ?: @"1st"];
            self.previewPerspectiveBtn.icon = self.perspectiveHideIcon ? nil : s_perspectiveImg;
            self.previewPerspectiveBtn.onClick = ^{
                if (weakSelf.callback) weakSelf.callback(TB_ACTION_PERSPECTIVE, 0, "");
            };
        }
        return self.previewPerspectiveBtn;
    } else if ([identifier isEqualToString:@"com.timi2506.touchbar.chat"]) {
        if (!self.previewChatBtn) {
            self.previewChatBtn = [[MinecraftButton alloc] initWithTitle:self.chatLabel ?: @"Chat"];
            self.previewChatBtn.icon = s_chatImg;
            self.previewChatBtn.onClick = ^{
                if (weakSelf.callback) weakSelf.callback(TB_ACTION_CHAT, 0, "");
            };
        }
        return self.previewChatBtn;
    } else if ([identifier isEqualToString:@"com.timi2506.touchbar.close_menu"]) {
        MinecraftButton *btn = [[MinecraftButton alloc] initWithTitle:@"✕ Back"];
        btn.customBgColor = [NSColor colorWithCalibratedRed:0.46 green:0.15 blue:0.16 alpha:1.0];
        btn.onClick = ^{
            if (weakSelf.callback) weakSelf.callback(TB_ACTION_CLOSE_MENU, 0, "");
        };
        return btn;
    }

    CustomTouchBarButtonDef *btnDef = self.customButtons[identifier];
    if (btnDef) {
        if (btnDef.holdable) {
            MinecraftHoldKeyButton *holdBtn = [[MinecraftHoldKeyButton alloc] initWithTitle:btnDef.label];
            holdBtn.customBgColor = btnDef.bgColor;
            holdBtn.onPress = ^{
                if (weakSelf.callback) {
                    const char *p = [btnDef.payload UTF8String];
                    int act = btnDef.isPluginControl ? TB_ACTION_PLUGIN_CONTROL_PRESS : TB_ACTION_KEY_PRESS;
                    weakSelf.callback(act, btnDef.intValue, p ? p : "");
                }
            };
            holdBtn.onRelease = ^{
                if (weakSelf.callback) {
                    const char *p = [btnDef.payload UTF8String];
                    int act = btnDef.isPluginControl ? TB_ACTION_PLUGIN_CONTROL_RELEASE : TB_ACTION_KEY_RELEASE;
                    weakSelf.callback(act, btnDef.intValue, p ? p : "");
                }
            };
            self.previewCustomViews[identifier] = holdBtn;
            return holdBtn;
        }
        NSString *title = (btnDef.iconOnly && btnDef.icon) ? @"" : btnDef.label;
        MinecraftButton *btn = [[MinecraftButton alloc] initWithTitle:title];
        btn.icon = btnDef.icon;
        btn.customBgColor = btnDef.bgColor;
        btn.activeBgColor = btnDef.activeBgColor;
        btn.toggleActive = btnDef.toggleActive;
        btn.progress = btnDef.progress;
        btn.progressColor = btnDef.progressColor;
        btn.onClick = ^{
            if (weakSelf.callback) {
                const char *p = [btnDef.payload UTF8String];
                weakSelf.callback(btnDef.actionType, btnDef.intValue, p ? p : "");
            }
        };
        self.previewCustomViews[identifier] = btn;
        return btn;
    }
    return nil;
}

- (void)syncPreviewPanel {
    if (!self.previewPanel || !self.previewPanel.isVisible) return;

    if (self.liveActivityShowing) {
        self.previewWorkspace.hidden = YES;
        self.previewLiveView.hidden = NO;
        [self.previewLiveView updateWithActivityId:self.liveActId
                                             title:self.liveTitle
                                          subtitle:self.liveSubtitle
                                        titleColor:self.liveTitleColor
                                     subtitleColor:self.liveSubtitleColor
                                           bgColor:self.liveBgColor
                                        flashColor:self.liveFlashColor
                                        flashCount:self.liveFlashCount
                                       dismissible:self.liveDismissible
                                       minimizable:self.liveMinimizable
                                          progress:self.liveProgress
                                     progressStyle:self.liveProgressStyle
                                     progressColor:self.liveProgressColor
                                              icon:self.liveIcon
                                           buttons:self.liveButtons];
        return;
    }

    self.previewLiveView.hidden = YES;
    self.previewWorkspace.hidden = NO;
    self.previewWorkspace.alignmentMode = self.alignmentMode;

    // Rebuild root stack arranged subviews
    NSArray<NSView*> *existing = [self.previewRootStack.arrangedSubviews copy];
    for (NSView *v in existing) {
        [self.previewRootStack removeArrangedSubview:v];
        [v removeFromSuperview];
    }
    [self.previewCustomViews removeAllObjects];

    for (NSString *ident in (self.activeItemIds ?: @[])) {
        NSView *v = [self makePreviewViewForIdentifier:ident];
        if (v && ![self.previewRootStack.arrangedSubviews containsObject:v]) {
            [self.previewRootStack addArrangedSubview:v];
        }
    }

    // Sync Hotbar slots
    if (self.previewHotbar) {
        NSArray<NSView*> *oldSlots = [self.previewHotbar.arrangedSubviews copy];
        for (NSView *v in oldSlots) {
            [self.previewHotbar removeArrangedSubview:v];
            [v removeFromSuperview];
        }
        [self.previewHotbar.slotViews removeAllObjects];
        __weak typeof(self) weakDel = self;
        for (NSDictionary *slotDef in (self.hotbarSlotDefs ?: @[])) {
            MinecraftSlotView *sv = [[MinecraftSlotView alloc] initWithFrame:NSMakeRect(0, 0, 30, 28)];
            sv.slotIndex = [slotDef[@"slot"] intValue];
            sv.isSelected = [slotDef[@"selected"] boolValue];
            sv.itemCount = [slotDef[@"count"] intValue];
            id imgObj = slotDef[@"image"];
            sv.itemImage = (imgObj && imgObj != [NSNull null]) ? (NSImage *)imgObj : nil;
            sv.onClick = ^(int slot) {
                if (weakDel.callback) weakDel.callback(TB_ACTION_HOTBAR, slot, "");
            };
            [self.previewHotbar addArrangedSubview:sv];
            [self.previewHotbar.slotViews addObject:sv];
        }
        [self.previewHotbar updateExactWidth];
    }

    // Sync Stats
    if (self.previewStats) {
        self.previewStats.health = self.statsHealth;
        self.previewStats.maxHealth = self.statsMaxHealth;
        self.previewStats.food = self.statsFood;
        self.previewStats.armor = self.statsArmor;
        [self.previewStats invalidateIntrinsicContentSize];
        [self.previewStats setNeedsDisplay:YES];
    }

    // Sync Perspective & Chat
    if (self.previewPerspectiveBtn) {
        self.previewPerspectiveBtn.title = self.perspectiveText ?: @"1st";
        self.previewPerspectiveBtn.icon = self.perspectiveHideIcon ? nil : s_perspectiveImg;
        [self.previewPerspectiveBtn invalidateIntrinsicContentSize];
        [self.previewPerspectiveBtn setNeedsDisplay:YES];
    }
    if (self.previewChatBtn) {
        self.previewChatBtn.title = self.chatLabel ?: @"Chat";
        [self.previewChatBtn invalidateIntrinsicContentSize];
        [self.previewChatBtn setNeedsDisplay:YES];
    }

    // Sync Minimized Tray
    NSStackView *tray = self.previewWorkspace.minimizedTray;
    NSArray<NSView*> *oldPills = [tray.arrangedSubviews copy];
    for (NSView *v in oldPills) {
        [tray removeArrangedSubview:v];
        [v removeFromSuperview];
    }
    __weak typeof(self) weakDel = self;
    for (MinimizedActivityDef *def in (self.pendingMinimizedActivities ?: @[])) {
        MinecraftMinimizedActivityPill *pill = [[MinecraftMinimizedActivityPill alloc] initWithDef:def];
        pill.onExpand = ^(NSString *actId) {
            if (weakDel.callback) {
                const char *cId = [actId UTF8String];
                weakDel.callback(TB_ACTION_LIVE_ACTIVITY_EXPAND, 0, cId ? cId : "");
            }
        };
        [tray addArrangedSubview:pill];
    }

    [self.previewWorkspace layoutWorkspace];
}

- (NSView *)viewForWidgetIdentifier:(NSString *)identifier {
    __weak typeof(self) weakSelf = self;

    if ([identifier isEqualToString:@"com.timi2506.touchbar.hotbar"]) {
        if (!self.hotbarContainer) {
            self.hotbarContainer = [[MinecraftHotbarContainerView alloc] init];
        }
        return self.hotbarContainer;
    } else if ([identifier isEqualToString:@"com.timi2506.touchbar.stats"]) {
        if (!self.statsView) {
            self.statsView = [[MinecraftTouchBarStatsView alloc] init];
        }
        return self.statsView;
    } else if ([identifier isEqualToString:@"com.timi2506.touchbar.perspective"]) {
        if (!self.perspectiveBtn) {
            self.perspectiveBtn = [[MinecraftButton alloc] initWithTitle:@"1st"];
            self.perspectiveBtn.icon = self.perspectiveHideIcon ? nil : s_perspectiveImg;
            self.perspectiveBtn.onClick = ^{
                if (weakSelf.callback) {
                    weakSelf.callback(TB_ACTION_PERSPECTIVE, 0, "");
                }
            };
        }
        return self.perspectiveBtn;
    } else if ([identifier isEqualToString:@"com.timi2506.touchbar.chat"]) {
        if (!self.chatBtn) {
            self.chatBtn = [[MinecraftButton alloc] initWithTitle:@"Chat"];
            self.chatBtn.icon = s_chatImg;
            self.chatBtn.onClick = ^{
                if (weakSelf.callback) {
                    weakSelf.callback(TB_ACTION_CHAT, 0, "");
                }
            };
        }
        return self.chatBtn;
    } else if ([identifier isEqualToString:@"com.timi2506.touchbar.close_menu"]) {
        MinecraftButton *btn = [[MinecraftButton alloc] initWithTitle:@"✕ Back"];
        btn.customBgColor = [NSColor colorWithCalibratedRed:0.46 green:0.15 blue:0.16 alpha:1.0];
        btn.onClick = ^{
            if (weakSelf.callback) {
                weakSelf.callback(TB_ACTION_CLOSE_MENU, 0, "");
            }
        };
        return btn;
    }

    CustomTouchBarButtonDef *btnDef = self.customButtons[identifier];
    if (btnDef) {
        if (btnDef.holdable) {
            MinecraftHoldKeyButton *holdBtn = [[MinecraftHoldKeyButton alloc] initWithTitle:btnDef.label];
            holdBtn.customBgColor = btnDef.bgColor;
            holdBtn.onPress = ^{
                if (weakSelf.callback) {
                    const char *p = [btnDef.payload UTF8String];
                    int act = btnDef.isPluginControl ? TB_ACTION_PLUGIN_CONTROL_PRESS : TB_ACTION_KEY_PRESS;
                    weakSelf.callback(act, btnDef.intValue, p ? p : "");
                }
            };
            holdBtn.onRelease = ^{
                if (weakSelf.callback) {
                    const char *p = [btnDef.payload UTF8String];
                    int act = btnDef.isPluginControl ? TB_ACTION_PLUGIN_CONTROL_RELEASE : TB_ACTION_KEY_RELEASE;
                    weakSelf.callback(act, btnDef.intValue, p ? p : "");
                }
            };
            self.customButtonViews[identifier] = holdBtn;
            return holdBtn;
        }
        NSString *title = (btnDef.iconOnly && btnDef.icon) ? @"" : btnDef.label;
        MinecraftButton *btn = [[MinecraftButton alloc] initWithTitle:title];
        btn.icon = btnDef.icon;
        btn.customBgColor = btnDef.bgColor;
        btn.activeBgColor = btnDef.activeBgColor;
        btn.toggleActive = btnDef.toggleActive;
        btn.progress = btnDef.progress;
        btn.progressColor = btnDef.progressColor;
        btn.onClick = ^{
            if (weakSelf.callback) {
                const char *p = [btnDef.payload UTF8String];
                weakSelf.callback(btnDef.actionType, btnDef.intValue, p ? p : "");
            }
        };
        self.customButtonViews[identifier] = btn;
        return btn;
    }

    if ([identifier hasPrefix:@"com.timi2506.touchbar.macro."]) {
        NSInteger idx = [[identifier stringByReplacingOccurrencesOfString:@"com.timi2506.touchbar.macro." withString:@""] integerValue];
        if (idx >= 0 && idx < (NSInteger)self.macroLabels.count) {
            NSString *label = self.macroLabels[idx];
            MinecraftButton *btn = [[MinecraftButton alloc] initWithTitle:label];
            btn.onClick = ^{
                if (weakSelf.callback && idx < (NSInteger)weakSelf.macroCommands.count) {
                    const char *cmd = [weakSelf.macroCommands[idx] UTF8String];
                    weakSelf.callback(TB_ACTION_MACRO, (int)idx, cmd ? cmd : "");
                }
            };
            return btn;
        }
    }

    return nil;
}

- (NSTouchBarItem *)touchBar:(NSTouchBar *)touchBar makeItemForIdentifier:(NSTouchBarItemIdentifier)identifier {
    __weak typeof(self) weakSelf = self;

    if ([identifier isEqualToString:@"com.timi2506.touchbar.root"]) {
        NSCustomTouchBarItem *item = [[NSCustomTouchBarItem alloc] initWithIdentifier:identifier];
        [self ensureRootContainer];
        item.view = self.workspaceView;
        return item;
    } else if ([identifier isEqualToString:@"com.timi2506.touchbar.live_activity"]) {
        NSCustomTouchBarItem *item = [[NSCustomTouchBarItem alloc] initWithIdentifier:identifier];
        if (!self.liveActivityView) {
            self.liveActivityView = [[MinecraftLiveActivityView alloc] initWithFrame:NSMakeRect(0, 0, 600, 30)];
            self.liveActivityView.onDismissCallback = ^{
                if (weakSelf.callback) {
                    weakSelf.callback(TB_ACTION_LIVE_ACTIVITY_DISMISS, 0, "");
                }
            };
            self.liveActivityView.onMinimizeCallback = ^{
                if (weakSelf.callback) {
                    weakSelf.callback(TB_ACTION_LIVE_ACTIVITY_MINIMIZE, 0, "");
                }
            };
            self.liveActivityView.onActionCallback = ^(int index, NSString *btnId) {
                if (weakSelf.callback) {
                    const char *cId = [btnId UTF8String];
                    weakSelf.callback(TB_ACTION_LIVE_ACTIVITY_BUTTON, index, cId ? cId : "");
                }
            };
        }
        item.view = self.liveActivityView;
        return item;
    }

    NSView *v = [self viewForWidgetIdentifier:identifier];
    if (v) {
        NSCustomTouchBarItem *item = [[NSCustomTouchBarItem alloc] initWithIdentifier:identifier];
        item.view = v;
        return item;
    }
    return nil;
}

@end

static TouchBarBridgeDelegate *s_delegate = nil;
static NSTouchBar *s_touchBar = nil;

void touchbar_init(TouchBarCallback cb) {
    dispatch_async(dispatch_get_main_queue(), ^{
        // Ensure default embedded Minecraft sprites are ready immediately
        if (!s_heartImg) s_heartImg = [[NSImage alloc] initWithData:[NSData dataWithBytes:s_default_heart_png length:s_default_heart_png_len]];
        if (!s_foodImg) s_foodImg = [[NSImage alloc] initWithData:[NSData dataWithBytes:s_default_food_png length:s_default_food_png_len]];
        if (!s_armorImg) s_armorImg = [[NSImage alloc] initWithData:[NSData dataWithBytes:s_default_armor_png length:s_default_armor_png_len]];
        if (!s_chatImg) s_chatImg = [[NSImage alloc] initWithData:[NSData dataWithBytes:s_default_chat_png length:s_default_chat_png_len]];
        if (!s_perspectiveImg) s_perspectiveImg = [[NSImage alloc] initWithData:[NSData dataWithBytes:s_default_spyglass_png length:s_default_spyglass_png_len]];

        if (!s_delegate) {
            s_delegate = [[TouchBarBridgeDelegate alloc] init];
            s_delegate.customButtons = [NSMutableDictionary dictionary];
            s_delegate.customButtonViews = [NSMutableDictionary dictionary];
            s_delegate.previewCustomViews = [NSMutableDictionary dictionary];
            s_delegate.macroLabels = [NSMutableArray array];
            s_delegate.macroCommands = [NSMutableArray array];
            s_delegate.pendingLiveButtons = [NSMutableArray array];
            s_delegate.pendingMinimizedActivities = [NSMutableArray array];
            s_delegate.hotbarSlotDefs = [NSMutableArray array];
            s_delegate.statsHealth = 20.0f;
            s_delegate.statsMaxHealth = 20.0f;
            s_delegate.statsFood = 20;
            s_delegate.statsArmor = 4;
            s_delegate.perspectiveText = @"1st";
            s_delegate.chatLabel = @"Chat";
            s_delegate.alignmentMode = 0;
        }
        s_delegate.callback = cb;

        if (!s_delegate.liveActivityView) {
            __weak typeof(s_delegate) weakDel = s_delegate;
            MinecraftLiveActivityView *lv = [[MinecraftLiveActivityView alloc] initWithFrame:NSMakeRect(0, 0, 600, 30)];
            lv.onDismissCallback = ^{
                if (weakDel.callback) {
                    weakDel.callback(TB_ACTION_LIVE_ACTIVITY_DISMISS, 0, "");
                }
            };
            lv.onMinimizeCallback = ^{
                if (weakDel.callback) {
                    weakDel.callback(TB_ACTION_LIVE_ACTIVITY_MINIMIZE, 0, "");
                }
            };
            lv.onActionCallback = ^(int index, NSString *btnId) {
                if (weakDel.callback) {
                    const char *cId = [btnId UTF8String];
                    weakDel.callback(TB_ACTION_LIVE_ACTIVITY_BUTTON, index, cId ? cId : "");
                }
            };
            s_delegate.liveActivityView = lv;
        }

        if (!s_touchBar) {
            s_touchBar = [[NSTouchBar alloc] init];
            s_touchBar.delegate = s_delegate;
            [s_delegate ensureRootContainer];
            s_touchBar.defaultItemIdentifiers = @[];
        }

        [NSApplication sharedApplication].touchBar = s_touchBar;
        for (NSWindow *win in [NSApplication sharedApplication].windows) {
            win.touchBar = s_touchBar;
        }
    });
}

// -------------------------------------------------------------
// Hotbar Slots Management (Tappable NSButton slots)
// -------------------------------------------------------------

void touchbar_clear_hotbar_slots() {
    dispatch_async(dispatch_get_main_queue(), ^{
        if (s_delegate) {
            [s_delegate.hotbarSlotDefs removeAllObjects];
        }
        if (s_delegate && s_delegate.hotbarContainer) {
            NSArray<NSView*> *existing = [s_delegate.hotbarContainer.arrangedSubviews copy];
            for (NSView *v in existing) {
                [s_delegate.hotbarContainer removeArrangedSubview:v];
                [v removeFromSuperview];
            }
            [s_delegate.hotbarContainer.slotViews removeAllObjects];
            [s_delegate.hotbarContainer updateExactWidth];
            if (s_delegate.workspaceView) {
                [s_delegate.workspaceView layoutWorkspace];
            }
            [s_delegate syncPreviewPanel];
        }
    });
}

void touchbar_add_hotbar_slot(int slotIndex, int isSelected, int count, const void *pngBytes, int pngLen) {
    NSData *data = (pngBytes && pngLen > 0) ? [NSData dataWithBytes:pngBytes length:pngLen] : nil;
    NSImage *img = data ? [[NSImage alloc] initWithData:data] : nil;

    dispatch_async(dispatch_get_main_queue(), ^{
        if (s_delegate) {
            [s_delegate.hotbarSlotDefs addObject:@{
                @"slot": @(slotIndex),
                @"selected": @(isSelected != 0),
                @"count": @(count),
                @"image": img ?: [NSNull null]
            }];
        }
        if (s_delegate && s_delegate.hotbarContainer) {
            MinecraftSlotView *slotView = [[MinecraftSlotView alloc] initWithFrame:NSMakeRect(0, 0, 30, 30)];
            slotView.slotIndex = slotIndex;
            slotView.isSelected = (isSelected != 0);
            slotView.itemImage = img;
            slotView.itemCount = count;
            slotView.onClick = ^(int slot) {
                if (s_delegate && s_delegate.callback) {
                    s_delegate.callback(TB_ACTION_HOTBAR, slot, "");
                }
            };
            [s_delegate.hotbarContainer addArrangedSubview:slotView];
            [s_delegate.hotbarContainer.slotViews addObject:slotView];
            [s_delegate.hotbarContainer updateExactWidth];
            if (s_delegate.workspaceView) {
                [s_delegate.workspaceView layoutWorkspace];
            }
            [s_delegate syncPreviewPanel];
        }
    });
}

void touchbar_update_hotbar_selection(int selectedSlot) {
    dispatch_async(dispatch_get_main_queue(), ^{
        if (s_delegate) {
            for (NSUInteger i = 0; i < s_delegate.hotbarSlotDefs.count; i++) {
                NSMutableDictionary *m = [s_delegate.hotbarSlotDefs[i] mutableCopy];
                m[@"selected"] = @([m[@"slot"] intValue] == selectedSlot);
                s_delegate.hotbarSlotDefs[i] = m;
            }
        }
        if (s_delegate && s_delegate.hotbarContainer) {
            for (MinecraftSlotView *slot in s_delegate.hotbarContainer.slotViews) {
                slot.isSelected = (slot.slotIndex == selectedSlot);
                [slot setNeedsDisplay:YES];
            }
        }
        if (s_delegate && s_delegate.previewHotbar) {
            for (MinecraftSlotView *slot in s_delegate.previewHotbar.slotViews) {
                slot.isSelected = (slot.slotIndex == selectedSlot);
                [slot setNeedsDisplay:YES];
            }
        }
    });
}

void touchbar_set_hud_icons(const void *heartBytes, int heartLen,
                            const void *foodBytes, int foodLen,
                            const void *armorBytes, int armorLen) {
    NSData *hData = (heartBytes && heartLen > 0) ? [NSData dataWithBytes:heartBytes length:heartLen] : nil;
    NSData *fData = (foodBytes && foodLen > 0) ? [NSData dataWithBytes:foodBytes length:foodLen] : nil;
    NSData *aData = (armorBytes && armorLen > 0) ? [NSData dataWithBytes:armorBytes length:armorLen] : nil;

    dispatch_async(dispatch_get_main_queue(), ^{
        if (hData) s_heartImg = [[NSImage alloc] initWithData:hData];
        if (fData) s_foodImg = [[NSImage alloc] initWithData:fData];
        if (aData) s_armorImg = [[NSImage alloc] initWithData:aData];

        if (s_delegate && s_delegate.statsView) {
            [s_delegate.statsView setNeedsDisplay:YES];
        }
    });
}

void touchbar_set_stats_values(float health, float maxHealth, int food, int armor) {
    dispatch_async(dispatch_get_main_queue(), ^{
        if (s_delegate) {
            s_delegate.statsHealth = health;
            s_delegate.statsMaxHealth = maxHealth;
            s_delegate.statsFood = food;
            s_delegate.statsArmor = armor;
        }
        if (s_delegate && s_delegate.statsView) {
            s_delegate.statsView.health = health;
            s_delegate.statsView.maxHealth = maxHealth;
            s_delegate.statsView.food = food;
            s_delegate.statsView.armor = armor;
            [s_delegate.statsView invalidateIntrinsicContentSize];
            [s_delegate.statsView setNeedsDisplay:YES];
            if (s_delegate.workspaceView) {
                [s_delegate.workspaceView layoutWorkspace];
            }
        }
        if (s_delegate) {
            [s_delegate syncPreviewPanel];
        }
    });
}

void touchbar_set_perspective(const char *perspectiveText) {
    if (!perspectiveText) return;
    NSString *raw = [NSString stringWithUTF8String:perspectiveText];
    BOOL hideIcon = [raw hasPrefix:@"\x01"];
    NSString *txt = hideIcon ? [raw substringFromIndex:1] : raw;
    dispatch_async(dispatch_get_main_queue(), ^{
        if (s_delegate) {
            s_delegate.perspectiveHideIcon = hideIcon;
            s_delegate.perspectiveText = txt;
        }
        if (s_delegate && s_delegate.perspectiveBtn) {
            s_delegate.perspectiveBtn.icon = hideIcon ? nil : s_perspectiveImg;
            s_delegate.perspectiveBtn.title = txt;
            [s_delegate.perspectiveBtn invalidateIntrinsicContentSize];
            [s_delegate.perspectiveBtn setNeedsDisplay:YES];
            if (s_delegate.workspaceView) {
                [s_delegate.workspaceView layoutWorkspace];
            }
        }
        if (s_delegate) {
            [s_delegate syncPreviewPanel];
        }
    });
}

void touchbar_set_chat_label(const char *chatLabel) {
    NSString *txt = chatLabel ? [NSString stringWithUTF8String:chatLabel] : @"Chat";
    dispatch_async(dispatch_get_main_queue(), ^{
        if (s_delegate) {
            s_delegate.chatLabel = txt;
        }
        if (s_delegate && s_delegate.chatBtn) {
            s_delegate.chatBtn.title = txt;
            [s_delegate.chatBtn invalidateIntrinsicContentSize];
            [s_delegate.chatBtn setNeedsDisplay:YES];
            if (s_delegate.workspaceView) {
                [s_delegate.workspaceView layoutWorkspace];
            }
        }
        if (s_delegate) {
            [s_delegate syncPreviewPanel];
        }
    });
}

void touchbar_set_alignment(int centered) {
    dispatch_async(dispatch_get_main_queue(), ^{
        if (!s_delegate) return;
        s_delegate.alignmentMode = (centered != 0) ? 1 : 0;
        if (s_delegate.workspaceView) {
            s_delegate.workspaceView.alignmentMode = s_delegate.alignmentMode;
            [s_delegate.workspaceView layoutWorkspace];
        }
        if (s_delegate.previewWorkspace) {
            s_delegate.previewWorkspace.alignmentMode = s_delegate.alignmentMode;
            [s_delegate.previewWorkspace layoutWorkspace];
        }
    });
}

void touchbar_clear_custom_buttons() {
    dispatch_async(dispatch_get_main_queue(), ^{
        if (s_delegate) {
            [s_delegate.customButtons removeAllObjects];
            [s_delegate.customButtonViews removeAllObjects];
        }
    });
}

void touchbar_register_button(const char *identifier, const char *label, const char *payload,
                              int actionType, int intValue, int iconOnly,
                              const void *iconPngBytes, int iconPngLen) {
    if (!identifier) return;
    NSString *ident = [NSString stringWithUTF8String:identifier];
    NSString *lbl = label ? [NSString stringWithUTF8String:label] : @"";
    NSString *pay = payload ? [NSString stringWithUTF8String:payload] : @"";
    NSData *data = (iconPngBytes && iconPngLen > 0) ? [NSData dataWithBytes:iconPngBytes length:iconPngLen] : nil;
    NSImage *img = data ? [[NSImage alloc] initWithData:data] : nil;

    dispatch_async(dispatch_get_main_queue(), ^{
        if (s_delegate) {
            CustomTouchBarButtonDef *def = [[CustomTouchBarButtonDef alloc] init];
            def.identifier = ident;
            def.label = lbl;
            def.payload = pay;
            def.actionType = actionType;
            def.intValue = intValue;
            def.iconOnly = iconOnly;
            def.holdable = NO;
            def.icon = img;
            s_delegate.customButtons[ident] = def;
        }
    });
}

void touchbar_register_hold_button(const char *identifier, const char *label, const char *payload,
                                   int intValue, int bgColorArgb) {
    if (!identifier) return;
    NSString *ident = [NSString stringWithUTF8String:identifier];
    NSString *lbl = label ? [NSString stringWithUTF8String:label] : @"";
    NSString *pay = payload ? [NSString stringWithUTF8String:payload] : @"";
    NSColor *bg = (bgColorArgb != 0) ? colorFromArgb(bgColorArgb) : nil;

    dispatch_async(dispatch_get_main_queue(), ^{
        if (s_delegate) {
            CustomTouchBarButtonDef *def = [[CustomTouchBarButtonDef alloc] init];
            def.identifier = ident;
            def.label = lbl;
            def.payload = pay;
            def.actionType = TB_ACTION_KEY_PRESS;
            def.intValue = intValue;
            def.iconOnly = 0;
            def.holdable = YES;
            def.bgColor = bg;
            s_delegate.customButtons[ident] = def;
        }
    });
}

void touchbar_clear_macros() {
    dispatch_async(dispatch_get_main_queue(), ^{
        if (s_delegate) {
            [s_delegate.macroLabels removeAllObjects];
            [s_delegate.macroCommands removeAllObjects];
        }
    });
}

void touchbar_add_macro(const char *label, const char *command) {
    if (!label || !command) return;
    NSString *lbl = [NSString stringWithUTF8String:label];
    NSString *cmd = [NSString stringWithUTF8String:command];
    dispatch_async(dispatch_get_main_queue(), ^{
        if (s_delegate) {
            [s_delegate.macroLabels addObject:lbl];
            [s_delegate.macroCommands addObject:cmd];
        }
    });
}

void touchbar_set_active_items(const char *itemsCsv) {
    NSString *csv = itemsCsv ? [NSString stringWithUTF8String:itemsCsv] : @"";
    NSArray *items = [csv componentsSeparatedByString:@","];
    dispatch_async(dispatch_get_main_queue(), ^{
        if (s_touchBar && s_delegate) {
            [s_delegate ensureRootContainer];

            NSArray<NSView*> *existing = [s_delegate.rootContainer.arrangedSubviews copy];
            for (NSView *v in existing) {
                [s_delegate.rootContainer removeArrangedSubview:v];
                [v removeFromSuperview];
            }

            NSMutableArray<NSString*> *cleanIds = [NSMutableArray array];
            BOOL hasAny = NO;
            for (NSString *item in items) {
                NSString *trimmed = [item stringByTrimmingCharactersInSet:[NSCharacterSet whitespaceCharacterSet]];
                if (trimmed.length > 0) {
                    NSView *v = [s_delegate viewForWidgetIdentifier:trimmed];
                    if (v && ![s_delegate.rootContainer.arrangedSubviews containsObject:v]) {
                        [s_delegate.rootContainer addArrangedSubview:v];
                        [cleanIds addObject:trimmed];
                        hasAny = YES;
                    }
                }
            }

            s_delegate.activeItemIds = cleanIds;
            s_delegate.liveActivityShowing = NO;
            // Pack all items inside scrollable workspace view so macOS NSTouchBar adds zero inter-item padding
            s_touchBar.defaultItemIdentifiers = hasAny ? @[@"com.timi2506.touchbar.root"] : @[];
            if (s_delegate.workspaceView) {
                [s_delegate.workspaceView layoutWorkspace];
            }
            [s_delegate syncPreviewPanel];
        }
    });
}

void touchbar_refresh() {
    dispatch_async(dispatch_get_main_queue(), ^{
        if (s_touchBar) {
            [NSApplication sharedApplication].touchBar = s_touchBar;
            for (NSWindow *win in [NSApplication sharedApplication].windows) {
                win.touchBar = s_touchBar;
            }
        }
    });
}

// -------------------------------------------------------------
// Live Activities C Bridge Functions
// -------------------------------------------------------------

void touchbar_clear_live_activity_buttons() {
    dispatch_async(dispatch_get_main_queue(), ^{
        if (s_delegate && s_delegate.pendingLiveButtons) {
            [s_delegate.pendingLiveButtons removeAllObjects];
        }
    });
}

void touchbar_add_live_activity_button(const char *btnId, const char *label, int bgColorArgb,
                                       const void *iconPngBytes, int iconPngLen) {
    NSString *bId = btnId ? [NSString stringWithUTF8String:btnId] : @"";
    NSString *lbl = label ? [NSString stringWithUTF8String:label] : @"";
    NSColor *bg = (bgColorArgb != 0) ? colorFromArgb(bgColorArgb) : nil;
    NSData *data = (iconPngBytes && iconPngLen > 0) ? [NSData dataWithBytes:iconPngBytes length:iconPngLen] : nil;
    NSImage *img = data ? [[NSImage alloc] initWithData:data] : nil;

    if ([lbl hasPrefix:@"sf:"]) {
        NSString *rest = [lbl substringFromIndex:3];
        NSRange sep = [rest rangeOfString:@"|"];
        NSString *symName = (sep.location != NSNotFound) ? [rest substringToIndex:sep.location] : rest;
        NSString *displayText = (sep.location != NSNotFound) ? [rest substringFromIndex:sep.location + 1] : @"";
        lbl = displayText;
        if (!img && symName.length > 0) {
            if (@available(macOS 11.0, *)) {
                NSImage *base = [NSImage imageWithSystemSymbolName:symName accessibilityDescription:nil];
                if (base) {
                    NSImageSymbolConfiguration *cfg = [NSImageSymbolConfiguration configurationWithPointSize:14.0 weight:NSFontWeightBold];
                    img = [base imageWithSymbolConfiguration:cfg] ?: base;
                    img.template = YES;
                }
            }
            if (!img && lbl.length == 0) {
                if ([symName isEqualToString:@"checkmark"]) {
                    lbl = @"✓";
                } else if ([symName isEqualToString:@"xmark"]) {
                    lbl = @"✕";
                } else {
                    lbl = symName;
                }
            }
        }
    }

    dispatch_async(dispatch_get_main_queue(), ^{
        if (s_delegate) {
            if (!s_delegate.pendingLiveButtons) {
                s_delegate.pendingLiveButtons = [NSMutableArray array];
            }
            LiveActivityButtonDef *def = [[LiveActivityButtonDef alloc] init];
            def.btnId = bId;
            def.label = lbl;
            def.bgColor = bg;
            def.icon = img;
            [s_delegate.pendingLiveButtons addObject:def];
        }
    });
}

void touchbar_show_live_activity(const char *activityId, const char *title, const char *subtitle,
                                 int titleColorArgb, int subtitleColorArgb,
                                 int bgColorArgb, int flashColorArgb,
                                 int flashCount, int dismissible, int minimizable,
                                 float progress, int progressStyle, int progressColorArgb,
                                 const void *iconPngBytes, int iconPngLen) {
    NSString *actId = activityId ? [NSString stringWithUTF8String:activityId] : @"";
    NSString *ttl = title ? [NSString stringWithUTF8String:title] : @"";
    NSString *sub = subtitle ? [NSString stringWithUTF8String:subtitle] : @"";
    NSColor *tCol = colorFromArgb(titleColorArgb);
    NSColor *sCol = colorFromArgb(subtitleColorArgb);
    NSColor *bCol = colorFromArgb(bgColorArgb);
    NSColor *fCol = colorFromArgb(flashColorArgb);
    NSColor *pCol = (progressColorArgb != 0) ? colorFromArgb(progressColorArgb) : tCol;
    NSData *data = (iconPngBytes && iconPngLen > 0) ? [NSData dataWithBytes:iconPngBytes length:iconPngLen] : nil;
    NSImage *img = data ? [[NSImage alloc] initWithData:data] : nil;

    dispatch_async(dispatch_get_main_queue(), ^{
        if (!s_delegate || !s_touchBar) return;

        if (!s_delegate.liveActivityView) {
            __weak typeof(s_delegate) weakDel = s_delegate;
            MinecraftLiveActivityView *lv = [[MinecraftLiveActivityView alloc] initWithFrame:NSMakeRect(0, 0, 600, 30)];
            lv.onDismissCallback = ^{
                if (weakDel.callback) {
                    weakDel.callback(TB_ACTION_LIVE_ACTIVITY_DISMISS, 0, "");
                }
            };
            lv.onMinimizeCallback = ^{
                if (weakDel.callback) {
                    weakDel.callback(TB_ACTION_LIVE_ACTIVITY_MINIMIZE, 0, "");
                }
            };
            lv.onActionCallback = ^(int index, NSString *btnId) {
                if (weakDel.callback) {
                    const char *cId = [btnId UTF8String];
                    weakDel.callback(TB_ACTION_LIVE_ACTIVITY_BUTTON, index, cId ? cId : "");
                }
            };
            s_delegate.liveActivityView = lv;
        }

        s_delegate.liveActivityShowing = YES;
        s_delegate.liveActId = actId;
        s_delegate.liveTitle = ttl;
        s_delegate.liveSubtitle = sub;
        s_delegate.liveTitleColor = tCol;
        s_delegate.liveSubtitleColor = sCol;
        s_delegate.liveBgColor = bCol;
        s_delegate.liveFlashColor = fCol;
        s_delegate.liveFlashCount = flashCount;
        s_delegate.liveDismissible = (dismissible != 0);
        s_delegate.liveMinimizable = (minimizable != 0);
        s_delegate.liveProgress = progress;
        s_delegate.liveProgressStyle = progressStyle;
        s_delegate.liveProgressColor = pCol;
        s_delegate.liveIcon = img;
        s_delegate.liveButtons = [s_delegate.pendingLiveButtons copy];

        [s_delegate.liveActivityView updateWithActivityId:actId
                                                    title:ttl
                                                 subtitle:sub
                                               titleColor:tCol
                                            subtitleColor:sCol
                                                  bgColor:bCol
                                               flashColor:fCol
                                               flashCount:flashCount
                                              dismissible:(dismissible != 0)
                                              minimizable:(minimizable != 0)
                                                 progress:progress
                                            progressStyle:progressStyle
                                            progressColor:pCol
                                                     icon:img
                                                  buttons:s_delegate.liveButtons];

        s_touchBar.defaultItemIdentifiers = @[@"com.timi2506.touchbar.live_activity"];
        [NSApplication sharedApplication].touchBar = s_touchBar;
        for (NSWindow *win in [NSApplication sharedApplication].windows) {
            win.touchBar = s_touchBar;
        }
        [s_delegate syncPreviewPanel];
    });
}

void touchbar_hide_live_activity() {
    dispatch_async(dispatch_get_main_queue(), ^{
        if (s_delegate) {
            s_delegate.liveActivityShowing = NO;
            if (s_delegate.liveActivityView) {
                [s_delegate.liveActivityView stopFlashAnimation];
            }
            if (s_delegate.previewLiveView) {
                [s_delegate.previewLiveView stopFlashAnimation];
            }
            [s_delegate syncPreviewPanel];
        }
    });
}

void touchbar_clear_minimized_activities() {
    dispatch_async(dispatch_get_main_queue(), ^{
        if (s_delegate && s_delegate.pendingMinimizedActivities) {
            [s_delegate.pendingMinimizedActivities removeAllObjects];
        }
    });
}

void touchbar_add_minimized_activity(const char *activityId, const char *compactLabel,
                                     int bgColorArgb, int accentColorArgb,
                                     float progress, int progressStyle, int progressColorArgb,
                                     const void *iconPngBytes, int iconPngLen) {
    NSString *actId = activityId ? [NSString stringWithUTF8String:activityId] : @"";
    NSString *lbl = compactLabel ? [NSString stringWithUTF8String:compactLabel] : @"";
    NSColor *bgCol = (bgColorArgb != 0) ? colorFromArgb(bgColorArgb) : nil;
    NSColor *accCol = (accentColorArgb != 0) ? colorFromArgb(accentColorArgb) : nil;
    NSColor *pCol = (progressColorArgb != 0) ? colorFromArgb(progressColorArgb) : accCol;
    NSData *data = (iconPngBytes && iconPngLen > 0) ? [NSData dataWithBytes:iconPngBytes length:iconPngLen] : nil;
    NSImage *img = data ? [[NSImage alloc] initWithData:data] : nil;

    dispatch_async(dispatch_get_main_queue(), ^{
        if (s_delegate) {
            if (!s_delegate.pendingMinimizedActivities) {
                s_delegate.pendingMinimizedActivities = [NSMutableArray array];
            }
            MinimizedActivityDef *def = [[MinimizedActivityDef alloc] init];
            def.activityId = actId;
            def.compactLabel = lbl;
            def.bgColor = bgCol;
            def.accentColor = accCol;
            def.progress = progress;
            def.progressStyle = progressStyle;
            def.progressColor = pCol;
            def.icon = img;
            [s_delegate.pendingMinimizedActivities addObject:def];
        }
    });
}

void touchbar_commit_minimized_activities() {
    dispatch_async(dispatch_get_main_queue(), ^{
        if (!s_delegate) return;
        [s_delegate ensureRootContainer];
        NSStackView *tray = s_delegate.workspaceView.minimizedTray;
        NSArray<NSView*> *existing = [tray.arrangedSubviews copy];
        for (NSView *v in existing) {
            [tray removeArrangedSubview:v];
            [v removeFromSuperview];
        }

        __weak typeof(s_delegate) weakDel = s_delegate;
        for (MinimizedActivityDef *def in s_delegate.pendingMinimizedActivities) {
            MinecraftMinimizedActivityPill *pill = [[MinecraftMinimizedActivityPill alloc] initWithDef:def];
            pill.onExpand = ^(NSString *actId) {
                if (weakDel.callback) {
                    const char *cId = [actId UTF8String];
                    weakDel.callback(TB_ACTION_LIVE_ACTIVITY_EXPAND, 0, cId ? cId : "");
                }
            };
            [tray addArrangedSubview:pill];
        }
        [s_delegate.workspaceView layoutWorkspace];
        [s_delegate syncPreviewPanel];
    });
}

void touchbar_update_live_activity_progress(const char *activityId, float progress, const char *compactLabel) {
    NSString *actId = activityId ? [NSString stringWithUTF8String:activityId] : @"";
    NSString *lbl = compactLabel ? [NSString stringWithUTF8String:compactLabel] : @"";
    dispatch_async(dispatch_get_main_queue(), ^{
        if (!s_delegate) return;
        if (s_delegate.liveActivityView && [s_delegate.liveActivityView.activityId isEqualToString:actId]) {
            s_delegate.liveActivityView.progress = progress;
            [s_delegate.liveActivityView setNeedsDisplay:YES];
        }
        if (s_delegate.previewLiveView && [s_delegate.previewLiveView.activityId isEqualToString:actId]) {
            s_delegate.previewLiveView.progress = progress;
            [s_delegate.previewLiveView setNeedsDisplay:YES];
        }
        if (s_delegate.workspaceView) {
            for (NSView *v in s_delegate.workspaceView.minimizedTray.arrangedSubviews) {
                if ([v isKindOfClass:[MinecraftMinimizedActivityPill class]]) {
                    MinecraftMinimizedActivityPill *pill = (MinecraftMinimizedActivityPill *)v;
                    if ([pill.activityId isEqualToString:actId]) {
                        pill.progress = progress;
                        if (lbl.length > 0 && ![pill.compactLabel isEqualToString:lbl]) {
                            pill.compactLabel = lbl;
                            [pill invalidateIntrinsicContentSize];
                            [s_delegate.workspaceView layoutWorkspace];
                        }
                        [pill setNeedsDisplay:YES];
                    }
                }
            }
        }
        if (s_delegate.previewWorkspace && s_delegate.previewPanel.isVisible) {
            for (NSView *v in s_delegate.previewWorkspace.minimizedTray.arrangedSubviews) {
                if ([v isKindOfClass:[MinecraftMinimizedActivityPill class]]) {
                    MinecraftMinimizedActivityPill *pill = (MinecraftMinimizedActivityPill *)v;
                    if ([pill.activityId isEqualToString:actId]) {
                        pill.progress = progress;
                        if (lbl.length > 0 && ![pill.compactLabel isEqualToString:lbl]) {
                            pill.compactLabel = lbl;
                            [pill invalidateIntrinsicContentSize];
                            [s_delegate.previewWorkspace layoutWorkspace];
                        }
                        [pill setNeedsDisplay:YES];
                    }
                }
            }
        }
    });
}

void touchbar_register_plugin_button(const char *identifier, const char *label, const char *controlId,
                                     int iconOnly, int bgColorArgb, int activeColorArgb,
                                     int toggleActive, float progress, int progressColorArgb,
                                     const void *iconPngBytes, int iconPngLen) {
    if (!identifier) return;
    NSString *ident = [NSString stringWithUTF8String:identifier];
    NSString *lbl = label ? [NSString stringWithUTF8String:label] : @"";
    NSString *cid = controlId ? [NSString stringWithUTF8String:controlId] : @"";
    NSColor *bg = (bgColorArgb != 0) ? colorFromArgb(bgColorArgb) : nil;
    NSColor *actBg = (activeColorArgb != 0) ? colorFromArgb(activeColorArgb) : nil;
    NSColor *pCol = (progressColorArgb != 0) ? colorFromArgb(progressColorArgb) : nil;
    NSData *data = (iconPngBytes && iconPngLen > 0) ? [NSData dataWithBytes:iconPngBytes length:iconPngLen] : nil;
    NSImage *img = data ? [[NSImage alloc] initWithData:data] : nil;

    dispatch_async(dispatch_get_main_queue(), ^{
        if (s_delegate) {
            CustomTouchBarButtonDef *def = [[CustomTouchBarButtonDef alloc] init];
            def.identifier = ident;
            def.label = lbl;
            def.payload = cid;
            def.actionType = TB_ACTION_PLUGIN_CONTROL_CLICK;
            def.intValue = 0;
            def.iconOnly = iconOnly;
            def.holdable = NO;
            def.isPluginControl = YES;
            def.toggleActive = (toggleActive != 0);
            def.progress = progress;
            def.bgColor = bg;
            def.activeBgColor = actBg;
            def.progressColor = pCol;
            def.icon = img;
            s_delegate.customButtons[ident] = def;
        }
    });
}

void touchbar_register_plugin_hold_button(const char *identifier, const char *label, const char *controlId, int bgColorArgb) {
    if (!identifier) return;
    NSString *ident = [NSString stringWithUTF8String:identifier];
    NSString *lbl = label ? [NSString stringWithUTF8String:label] : @"";
    NSString *cid = controlId ? [NSString stringWithUTF8String:controlId] : @"";
    NSColor *bg = (bgColorArgb != 0) ? colorFromArgb(bgColorArgb) : nil;

    dispatch_async(dispatch_get_main_queue(), ^{
        if (s_delegate) {
            CustomTouchBarButtonDef *def = [[CustomTouchBarButtonDef alloc] init];
            def.identifier = ident;
            def.label = lbl;
            def.payload = cid;
            def.actionType = TB_ACTION_PLUGIN_CONTROL_PRESS;
            def.intValue = 0;
            def.iconOnly = 0;
            def.holdable = YES;
            def.isPluginControl = YES;
            def.bgColor = bg;
            s_delegate.customButtons[ident] = def;
        }
    });
}

void touchbar_update_plugin_button(const char *identifier, const char *label, int toggleActive, float progress) {
    if (!identifier) return;
    NSString *ident = [NSString stringWithUTF8String:identifier];
    NSString *lbl = label ? [NSString stringWithUTF8String:label] : @"";
    dispatch_async(dispatch_get_main_queue(), ^{
        if (!s_delegate) return;
        CustomTouchBarButtonDef *def = s_delegate.customButtons[ident];
        if (def) {
            def.label = lbl;
            def.toggleActive = (toggleActive != 0);
            def.progress = progress;
        }
        NSView *v = s_delegate.customButtonViews[ident];
        if ([v isKindOfClass:[MinecraftButton class]]) {
            MinecraftButton *btn = (MinecraftButton *)v;
            NSString *nextTitle = (def && def.iconOnly && def.icon) ? @"" : lbl;
            BOOL sizeChanged = ![btn.title isEqualToString:nextTitle];
            btn.title = nextTitle;
            btn.toggleActive = (toggleActive != 0);
            btn.progress = progress;
            if (sizeChanged) {
                [btn invalidateIntrinsicContentSize];
                if (s_delegate.workspaceView) {
                    [s_delegate.workspaceView updateScrollContentSize];
                }
            }
            [btn setNeedsDisplay:YES];
        }
        NSView *pv = s_delegate.previewCustomViews[ident];
        if ([pv isKindOfClass:[MinecraftButton class]]) {
            MinecraftButton *pbtn = (MinecraftButton *)pv;
            NSString *nextTitle = (def && def.iconOnly && def.icon) ? @"" : lbl;
            BOOL sizeChanged = ![pbtn.title isEqualToString:nextTitle];
            pbtn.title = nextTitle;
            pbtn.toggleActive = (toggleActive != 0);
            pbtn.progress = progress;
            if (sizeChanged) {
                [pbtn invalidateIntrinsicContentSize];
                if (s_delegate.previewWorkspace) {
                    [s_delegate.previewWorkspace updateScrollContentSize];
                }
            }
            [pbtn setNeedsDisplay:YES];
        }
    });
}

void touchbar_set_preview_window_visible(int visible) {
    s_previewWindowVisible = (visible != 0) ? 1 : 0;
    dispatch_async(dispatch_get_main_queue(), ^{
        if (!s_delegate) return;
        if (visible != 0) {
            [s_delegate ensurePreviewPanel];
            NSWindow *mainWin = [NSApplication sharedApplication].keyWindow ?: [NSApplication sharedApplication].mainWindow;
            if (!mainWin && [NSApplication sharedApplication].windows.count > 0) {
                mainWin = [NSApplication sharedApplication].windows.firstObject;
            }
            if (mainWin && mainWin != s_delegate.previewPanel) {
                NSRect wf = mainWin.frame;
                NSRect pf = s_delegate.previewPanel.frame;
                CGFloat px = wf.origin.x + floor((wf.size.width - pf.size.width) / 2.0);
                CGFloat py = wf.origin.y + wf.size.height - pf.size.height - 64.0;
                [s_delegate.previewPanel setFrameOrigin:NSMakePoint(px, py)];
            } else {
                [s_delegate.previewPanel center];
            }
            [s_delegate.previewPanel orderFrontRegardless];
            [s_delegate syncPreviewPanel];
        } else if (s_delegate.previewPanel) {
            [s_delegate.previewPanel orderOut:nil];
        }
    });
}

int touchbar_is_preview_window_visible() {
    return s_previewWindowVisible;
}
