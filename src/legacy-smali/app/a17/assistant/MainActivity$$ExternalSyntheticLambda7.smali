.class public final synthetic Lapp/a17/assistant/MainActivity$$ExternalSyntheticLambda7;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Landroid/content/DialogInterface$OnCancelListener;


# instance fields
.field public final synthetic f$0:Lapp/a17/assistant/MainActivity;

.field public final synthetic f$1:Z


# direct methods
.method public synthetic constructor <init>(Lapp/a17/assistant/MainActivity;Z)V
    .registers 3

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lapp/a17/assistant/MainActivity$$ExternalSyntheticLambda7;->f$0:Lapp/a17/assistant/MainActivity;

    iput-boolean p2, p0, Lapp/a17/assistant/MainActivity$$ExternalSyntheticLambda7;->f$1:Z

    return-void
.end method


# virtual methods
.method public final onCancel(Landroid/content/DialogInterface;)V
    .registers 4

    .line 0
    iget-object v0, p0, Lapp/a17/assistant/MainActivity$$ExternalSyntheticLambda7;->f$0:Lapp/a17/assistant/MainActivity;

    iget-boolean v1, p0, Lapp/a17/assistant/MainActivity$$ExternalSyntheticLambda7;->f$1:Z

    invoke-virtual {v0, v1, p1}, Lapp/a17/assistant/MainActivity;->lambda$30$app-a17-assistant-MainActivity(ZLandroid/content/DialogInterface;)V

    return-void
.end method
