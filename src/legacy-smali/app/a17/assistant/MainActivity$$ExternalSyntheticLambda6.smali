.class public final synthetic Lapp/a17/assistant/MainActivity$$ExternalSyntheticLambda6;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Landroid/content/DialogInterface$OnClickListener;


# instance fields
.field public final synthetic f$0:Lapp/a17/assistant/MainActivity;

.field public final synthetic f$1:Lapp/a17/assistant/Action;

.field public final synthetic f$2:Z


# direct methods
.method public synthetic constructor <init>(Lapp/a17/assistant/MainActivity;Lapp/a17/assistant/Action;Z)V
    .registers 4

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lapp/a17/assistant/MainActivity$$ExternalSyntheticLambda6;->f$0:Lapp/a17/assistant/MainActivity;

    iput-object p2, p0, Lapp/a17/assistant/MainActivity$$ExternalSyntheticLambda6;->f$1:Lapp/a17/assistant/Action;

    iput-boolean p3, p0, Lapp/a17/assistant/MainActivity$$ExternalSyntheticLambda6;->f$2:Z

    return-void
.end method


# virtual methods
.method public final onClick(Landroid/content/DialogInterface;I)V
    .registers 6

    .line 0
    iget-object v0, p0, Lapp/a17/assistant/MainActivity$$ExternalSyntheticLambda6;->f$0:Lapp/a17/assistant/MainActivity;

    iget-object v1, p0, Lapp/a17/assistant/MainActivity$$ExternalSyntheticLambda6;->f$1:Lapp/a17/assistant/Action;

    iget-boolean v2, p0, Lapp/a17/assistant/MainActivity$$ExternalSyntheticLambda6;->f$2:Z

    invoke-virtual {v0, v1, v2, p1, p2}, Lapp/a17/assistant/MainActivity;->lambda$29$app-a17-assistant-MainActivity(Lapp/a17/assistant/Action;ZLandroid/content/DialogInterface;I)V

    return-void
.end method
