.class public final Lapp/a17/assistant/LumaTile;
.super Landroid/service/quicksettings/TileService;
.source "LumaTile.java"


# direct methods
.method public static synthetic $r8$lambda$s1tham10QFyjYNGlr3RWsfzMIY4(Lapp/a17/assistant/LumaTile;)V
    .registers 1

    invoke-direct {p0}, Lapp/a17/assistant/LumaTile;->openLuma()V

    return-void
.end method

.method public constructor <init>()V
    .registers 1

    .line 6
    invoke-direct {p0}, Landroid/service/quicksettings/TileService;-><init>()V

    return-void
.end method

.method private openLuma()V
    .registers 4

    .line 13
    new-instance v0, Landroid/content/Intent;

    const-class v1, Lapp/a17/assistant/MainActivity;

    invoke-direct {v0, p0, v1}, Landroid/content/Intent;-><init>(Landroid/content/Context;Ljava/lang/Class;)V

    const/high16 v1, 0x10000000

    invoke-virtual {v0, v1}, Landroid/content/Intent;->addFlags(I)Landroid/content/Intent;

    move-result-object v0

    .line 14
    sget v1, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v2, 0x22

    if-lt v1, v2, :cond_1f

    const/16 v1, 0x11

    const/high16 v2, 0xc000000

    invoke-static {p0, v1, v0, v2}, Landroid/app/PendingIntent;->getActivity(Landroid/content/Context;ILandroid/content/Intent;I)Landroid/app/PendingIntent;

    move-result-object v0

    invoke-virtual {p0, v0}, Lapp/a17/assistant/LumaTile;->startActivityAndCollapse(Landroid/app/PendingIntent;)V

    goto :goto_22

    .line 15
    :cond_1f
    invoke-virtual {p0, v0}, Lapp/a17/assistant/LumaTile;->startActivityAndCollapse(Landroid/content/Intent;)V

    .line 16
    :goto_22
    return-void
.end method


# virtual methods
.method public onClick()V
    .registers 2

    .line 8
    invoke-super {p0}, Landroid/service/quicksettings/TileService;->onClick()V

    .line 9
    invoke-virtual {p0}, Lapp/a17/assistant/LumaTile;->isLocked()Z

    move-result v0

    if-eqz v0, :cond_12

    new-instance v0, Lapp/a17/assistant/LumaTile$$ExternalSyntheticLambda0;

    invoke-direct {v0, p0}, Lapp/a17/assistant/LumaTile$$ExternalSyntheticLambda0;-><init>(Lapp/a17/assistant/LumaTile;)V

    invoke-virtual {p0, v0}, Lapp/a17/assistant/LumaTile;->unlockAndRun(Ljava/lang/Runnable;)V

    return-void

    .line 10
    :cond_12
    invoke-direct {p0}, Lapp/a17/assistant/LumaTile;->openLuma()V

    .line 11
    return-void
.end method
