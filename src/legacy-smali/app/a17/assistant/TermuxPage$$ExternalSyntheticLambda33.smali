.class public final synthetic Lapp/a17/assistant/TermuxPage$$ExternalSyntheticLambda33;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Lapp/a17/assistant/TermuxPage;

.field public final synthetic f$1:I


# direct methods
.method public synthetic constructor <init>(Lapp/a17/assistant/TermuxPage;I)V
    .registers 3

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lapp/a17/assistant/TermuxPage$$ExternalSyntheticLambda33;->f$0:Lapp/a17/assistant/TermuxPage;

    iput p2, p0, Lapp/a17/assistant/TermuxPage$$ExternalSyntheticLambda33;->f$1:I

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 3

    .line 0
    iget-object v0, p0, Lapp/a17/assistant/TermuxPage$$ExternalSyntheticLambda33;->f$0:Lapp/a17/assistant/TermuxPage;

    iget v1, p0, Lapp/a17/assistant/TermuxPage$$ExternalSyntheticLambda33;->f$1:I

    invoke-virtual {v0, v1}, Lapp/a17/assistant/TermuxPage;->lambda$24$app-a17-assistant-TermuxPage(I)V

    return-void
.end method
