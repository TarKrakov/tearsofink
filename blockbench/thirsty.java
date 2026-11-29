// Made with Blockbench 5.2.2
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class thirsty<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "thirsty"), "main");
	private final ModelPart main;
	private final ModelPart body_main;
	private final ModelPart hand_r;
	private final ModelPart hand_r_1;
	private final ModelPart hand_r_2;
	private final ModelPart hand_l;
	private final ModelPart hand_l_1;
	private final ModelPart hand_l_2;
	private final ModelPart body_1;
	private final ModelPart body_2;
	private final ModelPart body_3;
	private final ModelPart leg_r;
	private final ModelPart leg_r_1;
	private final ModelPart leg_l;
	private final ModelPart leg_l_1;
	private final ModelPart head_with_neck;
	private final ModelPart head;

	public thirsty(ModelPart root) {
		this.main = root.getChild("main");
		this.body_main = this.main.getChild("body_main");
		this.hand_r = this.body_main.getChild("hand_r");
		this.hand_r_1 = this.hand_r.getChild("hand_r_1");
		this.hand_r_2 = this.hand_r.getChild("hand_r_2");
		this.hand_l = this.body_main.getChild("hand_l");
		this.hand_l_1 = this.hand_l.getChild("hand_l_1");
		this.hand_l_2 = this.hand_l.getChild("hand_l_2");
		this.body_1 = this.body_main.getChild("body_1");
		this.body_2 = this.body_main.getChild("body_2");
		this.body_3 = this.body_main.getChild("body_3");
		this.leg_r = this.body_3.getChild("leg_r");
		this.leg_r_1 = this.leg_r.getChild("leg_r_1");
		this.leg_l = this.body_3.getChild("leg_l");
		this.leg_l_1 = this.leg_l.getChild("leg_l_1");
		this.head_with_neck = this.body_main.getChild("head_with_neck");
		this.head = this.head_with_neck.getChild("head");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition main = partdefinition.addOrReplaceChild("main", CubeListBuilder.create(), PartPose.offset(1.0F, 24.0F, -2.0F));

		PartDefinition body_main = main.addOrReplaceChild("body_main", CubeListBuilder.create(), PartPose.offset(0.0F, -14.0F, 0.0F));

		PartDefinition hand_r = body_main.addOrReplaceChild("hand_r", CubeListBuilder.create(), PartPose.offset(-3.5F, -1.0F, -1.5F));

		PartDefinition hand_r_1 = hand_r.addOrReplaceChild("hand_r_1", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition cube_r1 = hand_r_1.addOrReplaceChild("cube_r1", CubeListBuilder.create().texOffs(12, 30).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-2.5F, 5.475F, -0.8789F, -0.3431F, 0.2751F, 0.0393F));

		PartDefinition cube_r2 = hand_r_1.addOrReplaceChild("cube_r2", CubeListBuilder.create().texOffs(26, 20).addBox(1.0F, -2.0F, -3.0F, 3.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.0F, 2.0F, 1.5F, -0.4363F, 0.0F, 0.0F));

		PartDefinition hand_r_2 = hand_r.addOrReplaceChild("hand_r_2", CubeListBuilder.create(), PartPose.offset(-2.0F, 4.0F, -0.5F));

		PartDefinition cube_r3 = hand_r_2.addOrReplaceChild("cube_r3", CubeListBuilder.create().texOffs(0, 27).addBox(-0.5F, -7.0F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.5F, 6.475F, -2.1289F, -0.3431F, 0.2751F, -0.4843F));

		PartDefinition hand_l = body_main.addOrReplaceChild("hand_l", CubeListBuilder.create(), PartPose.offset(3.5F, -1.0F, -1.5F));

		PartDefinition hand_l_1 = hand_l.addOrReplaceChild("hand_l_1", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition cube_r4 = hand_l_1.addOrReplaceChild("cube_r4", CubeListBuilder.create().texOffs(16, 30).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.5F, 5.475F, -0.8789F, -0.3431F, -0.2751F, -0.0393F));

		PartDefinition cube_r5 = hand_l_1.addOrReplaceChild("cube_r5", CubeListBuilder.create().texOffs(26, 26).addBox(-4.0F, -2.0F, -3.0F, 3.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(4.0F, 2.0F, 1.5F, -0.4363F, 0.0F, 0.0F));

		PartDefinition hand_l_2 = hand_l.addOrReplaceChild("hand_l_2", CubeListBuilder.create(), PartPose.offset(2.0F, 4.0F, -0.5F));

		PartDefinition cube_r6 = hand_l_2.addOrReplaceChild("cube_r6", CubeListBuilder.create().texOffs(4, 27).addBox(-0.5F, -7.0F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-2.5F, 6.475F, -2.1289F, -0.3431F, -0.2751F, 0.4843F));

		PartDefinition body_1 = body_main.addOrReplaceChild("body_1", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 1.5F));

		PartDefinition back_outgrowth2_r1 = body_1.addOrReplaceChild("back_outgrowth2_r1", CubeListBuilder.create().texOffs(28, 12).addBox(-0.5F, -0.75F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.5382F, 1.3386F, -0.5672F, 0.0F, 0.0F));

		PartDefinition back_outgrowth1_r1 = body_1.addOrReplaceChild("back_outgrowth1_r1", CubeListBuilder.create().texOffs(8, 27).addBox(-0.5F, -2.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -3.8365F, -0.2627F, -0.4363F, 0.0F, 0.0F));

		PartDefinition back_outgrowth_r1 = body_1.addOrReplaceChild("back_outgrowth_r1", CubeListBuilder.create().texOffs(28, 8).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -4.2286F, -2.2866F, -0.2182F, 0.0F, 0.0F));

		PartDefinition cube_r7 = body_1.addOrReplaceChild("cube_r7", CubeListBuilder.create().texOffs(0, 0).addBox(-3.0F, -2.0F, -3.0F, 6.0F, 4.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -1.5F, -0.4363F, 0.0F, 0.0F));

		PartDefinition body_2 = body_main.addOrReplaceChild("body_2", CubeListBuilder.create(), PartPose.offset(0.0F, 2.5F, 5.0F));

		PartDefinition cube_r8 = body_2.addOrReplaceChild("cube_r8", CubeListBuilder.create().texOffs(22, 0).addBox(-1.0F, -2.0F, -3.0F, 2.0F, 1.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.5F, -2.0F, -0.5236F, 0.0F, 0.0F));

		PartDefinition body_3 = body_main.addOrReplaceChild("body_3", CubeListBuilder.create().texOffs(12, 24).addBox(-2.0F, -2.0F, -1.5F, 4.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 4.0F, 5.5F));

		PartDefinition leg_r = body_3.addOrReplaceChild("leg_r", CubeListBuilder.create(), PartPose.offset(-2.0F, 0.0F, -0.5F));

		PartDefinition cube_r9 = leg_r.addOrReplaceChild("cube_r9", CubeListBuilder.create().texOffs(0, 25).addBox(-2.0F, -2.0F, 1.0F, 5.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-2.5F, 2.0F, -1.0F, 1.5708F, 1.3526F, 1.5708F));

		PartDefinition leg_r_1 = leg_r.addOrReplaceChild("leg_r_1", CubeListBuilder.create(), PartPose.offset(-1.0F, 1.5F, -4.5F));

		PartDefinition cube_r10 = leg_r_1.addOrReplaceChild("cube_r10", CubeListBuilder.create().texOffs(22, 6).addBox(-5.0F, -0.5F, -0.5F, 8.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 5.1801F, 1.74F, 1.5708F, -0.4363F, 1.5708F));

		PartDefinition leg_l = body_3.addOrReplaceChild("leg_l", CubeListBuilder.create(), PartPose.offset(2.0F, 0.0F, -0.5F));

		PartDefinition cube_r11 = leg_l.addOrReplaceChild("cube_r11", CubeListBuilder.create().texOffs(26, 24).addBox(-3.0F, -2.0F, 1.0F, 5.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.5F, 2.0F, -1.0F, 1.5708F, -1.3526F, -1.5708F));

		PartDefinition leg_l_1 = leg_l.addOrReplaceChild("leg_l_1", CubeListBuilder.create(), PartPose.offset(1.0F, 1.5F, -4.5F));

		PartDefinition cube_r12 = leg_l_1.addOrReplaceChild("cube_r12", CubeListBuilder.create().texOffs(26, 18).addBox(-3.0F, -0.5F, -0.5F, 8.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 5.1801F, 1.74F, 1.5708F, 0.4363F, -1.5708F));

		PartDefinition head_with_neck = body_main.addOrReplaceChild("head_with_neck", CubeListBuilder.create().texOffs(12, 18).addBox(-1.0F, -1.0F, -4.0F, 2.0F, 1.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, -3.0F));

		PartDefinition head = head_with_neck.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.offset(0.0F, -1.0F, -2.0F));

		PartDefinition cloth&skin1_r1 = head.addOrReplaceChild("cloth&skin1_r1", CubeListBuilder.create().texOffs(16, 9).addBox(-1.0F, -2.0F, -3.0F, 0.0F, 3.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(0, 16).addBox(3.1F, -2.0F, -3.0F, 0.0F, 3.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(0, 9).addBox(-0.95F, -2.0F, -3.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-1.05F, 1.0F, -2.0F, -1.4399F, 0.0F, 0.0F));

		return LayerDefinition.create(meshdefinition, 64, 64);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {

	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		main.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}
}