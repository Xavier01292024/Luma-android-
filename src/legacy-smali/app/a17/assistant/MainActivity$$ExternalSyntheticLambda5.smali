.class public final synthetic Lapp/a17/assistant/MainActivity$$ExternalSyntheticLambda5;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Landroid/content/DialogInterface$OnClickListener;


# instance fields
.field public final synthetic f$0:Lapp/a17/assistant/MainActivity;

.field public final synthetic f$1:Z


# direct methods
.method public synthetic constructor <init>(Lapp/a17/assistant/MainActivity;Z)V
    .registers 3

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lapp/a17/assistant/MainActivity$$ExternalSyntheticLambda5;->f$0:Lapp/a17/assistant/MainActivity;

    iput-boolean p2, p0, Lapp/a17/assistant/MainActivity$$ExternalSyntheticLambda5;->f$1:Z

    return-void
.end method


# virtual methods
.method public final onClick(Landroid/content/DialogInterface;I)V
    .registers 5

    .line 0
    iget-object v0, p0, Lapp/a17/assistant/MainActivity$$ExternalSyntheticLambda5;->f$0:Lapp/a17/assistant/MainActivity;

    iget-boolean v1, p0, Lapp/a17/assistant/MainActivity$$ExternalSyntheticLambda5;->f$1:Z

    invoke-virtual {v0, v1, p1, p2}, Lapp/a17/assistant/MainActivity;->lambda$28$app-a17-assistant-MainActivity(ZLandroid/content/DialogInterface;I)V

    return-void
.end method
