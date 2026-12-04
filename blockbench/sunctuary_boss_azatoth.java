// Made with Blockbench 5.2.4
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class sunctuary_boss_azatoth<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "sunctuary_boss_azatoth"), "main");
	private final ModelPart main;
	private final ModelPart hand_r;
	private final ModelPart hand_r_1;
	private final ModelPart hand_r_2;
	private final ModelPart hand_r_3;
	private final ModelPart hand_r_finger_1;
	private final ModelPart hand_l_finger_;
	private final ModelPart hand_l_finger_2_;
	private final ModelPart hand_r_finger_3;
	private final ModelPart hand_r_finger_3_3;
	private final ModelPart hand_r_finger_4;
	private final ModelPart hand_r_finger_4_4;
	private final ModelPart hand_r_finger_5;
	private final ModelPart hand_r_finger_5_5;
	private final ModelPart hand_l;
	private final ModelPart hand_l_1;
	private final ModelPart hand_l_2;
	private final ModelPart hand_l_3;
	private final ModelPart hand_l_finger_1;
	private final ModelPart hand_l_finger_2;
	private final ModelPart hand_l_finger_2_2;
	private final ModelPart hand_l_finger_3;
	private final ModelPart hand_l_finger_3_3;
	private final ModelPart hand_l_finger_4;
	private final ModelPart hand_l_finger_4_4;
	private final ModelPart hand_l_finger_5;
	private final ModelPart hand_l_finger_5_5;
	private final ModelPart staff;
	private final ModelPart torso;
	private final ModelPart body_1;
	private final ModelPart body_2;
	private final ModelPart body_3;
	private final ModelPart head_with_neck;
	private final ModelPart head_without_neck;
	private final ModelPart nose;
	private final ModelPart leg_l;
	private final ModelPart leg_l_1;
	private final ModelPart leg_l_2;
	private final ModelPart leg_r;
	private final ModelPart leg_r_1;
	private final ModelPart leg_r_2;

	public sunctuary_boss_azatoth(ModelPart root) {
		this.main = root.getChild("main");
		this.hand_r = this.main.getChild("hand_r");
		this.hand_r_1 = this.hand_r.getChild("hand_r_1");
		this.hand_r_2 = this.hand_r.getChild("hand_r_2");
		this.hand_r_3 = this.hand_r_2.getChild("hand_r_3");
		this.hand_r_finger_1 = this.hand_r_3.getChild("hand_r_finger_1");
		this.hand_l_finger_ = this.hand_r_3.getChild("hand_l_finger_");
		this.hand_l_finger_2_ = this.hand_l_finger_.getChild("hand_l_finger_2_");
		this.hand_r_finger_3 = this.hand_r_3.getChild("hand_r_finger_3");
		this.hand_r_finger_3_3 = this.hand_r_finger_3.getChild("hand_r_finger_3_3");
		this.hand_r_finger_4 = this.hand_r_3.getChild("hand_r_finger_4");
		this.hand_r_finger_4_4 = this.hand_r_finger_4.getChild("hand_r_finger_4_4");
		this.hand_r_finger_5 = this.hand_r_3.getChild("hand_r_finger_5");
		this.hand_r_finger_5_5 = this.hand_r_finger_5.getChild("hand_r_finger_5_5");
		this.hand_l = this.main.getChild("hand_l");
		this.hand_l_1 = this.hand_l.getChild("hand_l_1");
		this.hand_l_2 = this.hand_l.getChild("hand_l_2");
		this.hand_l_3 = this.hand_l_2.getChild("hand_l_3");
		this.hand_l_finger_1 = this.hand_l_3.getChild("hand_l_finger_1");
		this.hand_l_finger_2 = this.hand_l_3.getChild("hand_l_finger_2");
		this.hand_l_finger_2_2 = this.hand_l_finger_2.getChild("hand_l_finger_2_2");
		this.hand_l_finger_3 = this.hand_l_3.getChild("hand_l_finger_3");
		this.hand_l_finger_3_3 = this.hand_l_finger_3.getChild("hand_l_finger_3_3");
		this.hand_l_finger_4 = this.hand_l_3.getChild("hand_l_finger_4");
		this.hand_l_finger_4_4 = this.hand_l_finger_4.getChild("hand_l_finger_4_4");
		this.hand_l_finger_5 = this.hand_l_3.getChild("hand_l_finger_5");
		this.hand_l_finger_5_5 = this.hand_l_finger_5.getChild("hand_l_finger_5_5");
		this.staff = this.hand_l_3.getChild("staff");
		this.torso = this.main.getChild("torso");
		this.body_1 = this.torso.getChild("body_1");
		this.body_2 = this.torso.getChild("body_2");
		this.body_3 = this.torso.getChild("body_3");
		this.head_with_neck = this.torso.getChild("head_with_neck");
		this.head_without_neck = this.head_with_neck.getChild("head_without_neck");
		this.nose = this.head_without_neck.getChild("nose");
		this.leg_l = this.main.getChild("leg_l");
		this.leg_l_1 = this.leg_l.getChild("leg_l_1");
		this.leg_l_2 = this.leg_l.getChild("leg_l_2");
		this.leg_r = this.main.getChild("leg_r");
		this.leg_r_1 = this.leg_r.getChild("leg_r_1");
		this.leg_r_2 = this.leg_r.getChild("leg_r_2");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition main = partdefinition.addOrReplaceChild("main", CubeListBuilder.create(), PartPose.offset(-7.0F, -41.0F, -2.0F));

		PartDefinition hand_r = main.addOrReplaceChild("hand_r", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0873F));

		PartDefinition hand_r_1 = hand_r.addOrReplaceChild("hand_r_1", CubeListBuilder.create().texOffs(96, 103).addBox(-6.0F, 7.0F, -2.0F, 3.0F, 13.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition cube_r1 = hand_r_1.addOrReplaceChild("cube_r1", CubeListBuilder.create().texOffs(38, 83).addBox(-3.0F, -2.0F, -4.0F, 6.0F, 5.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(96, 93).addBox(-10.0F, -1.5F, 2.0F, 9.0F, 8.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(96, 48).addBox(-10.0F, -1.5F, -6.0F, 9.0F, 8.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(38, 94).addBox(-11.0F, -3.0F, -4.0F, 3.0F, 10.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(48, 4).addBox(-8.0F, -5.0F, -5.0F, 7.0F, 9.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-5.0F, 1.0019F, 1.0872F, -0.0436F, 0.0F, 0.0F));

		PartDefinition hand_r_2 = hand_r.addOrReplaceChild("hand_r_2", CubeListBuilder.create().texOffs(14, 107).addBox(-1.5F, 0.0F, -2.0F, 3.0F, 12.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, 22.0F, 0.0F, 0.0F, 1.5708F, -0.1309F));

		PartDefinition hand_r_3 = hand_r_2.addOrReplaceChild("hand_r_3", CubeListBuilder.create().texOffs(108, 112).addBox(-2.5F, 0.0F, -1.0F, 5.0F, 6.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.0F, -1.0F, -0.0873F, 0.0F, 0.0F));

		PartDefinition hand_r_finger_1 = hand_r_3.addOrReplaceChild("hand_r_finger_1", CubeListBuilder.create(), PartPose.offset(3.5F, 1.5F, 1.0F));

		PartDefinition cube_r2 = hand_r_finger_1.addOrReplaceChild("cube_r2", CubeListBuilder.create().texOffs(30, 49).addBox(-0.5F, 0.0F, -1.0F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.1745F, 0.0F, 0.0F));

		PartDefinition hand_l_finger_ = hand_r_3.addOrReplaceChild("hand_l_finger_", CubeListBuilder.create().texOffs(88, 109).addBox(-0.5F, 0.0F, -1.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.25F, 6.5F, 0.5F, -0.1309F, 0.0F, 0.0F));

		PartDefinition hand_l_finger_2_ = hand_l_finger_.addOrReplaceChild("hand_l_finger_2_", CubeListBuilder.create().texOffs(94, 34).addBox(-0.5F, 0.0F, -1.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 2.5F, 0.0F, 0.5672F, 0.0F, 0.0F));

		PartDefinition hand_r_finger_3 = hand_r_3.addOrReplaceChild("hand_r_finger_3", CubeListBuilder.create().texOffs(66, 83).addBox(-0.5F, 0.0F, -1.0F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.75F, 6.5F, 0.0F, 0.1745F, 0.0F, 0.0F));

		PartDefinition hand_r_finger_3_3 = hand_r_finger_3.addOrReplaceChild("hand_r_finger_3_3", CubeListBuilder.create().texOffs(66, 88).addBox(-0.5F, 0.0F, -1.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 4.5F, 0.0F, 0.4363F, 0.0F, 0.0F));

		PartDefinition hand_r_finger_4 = hand_r_3.addOrReplaceChild("hand_r_finger_4", CubeListBuilder.create().texOffs(62, 88).addBox(-0.5F, 0.0F, -1.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-0.75F, 6.5F, 0.0F, 0.3054F, 0.0F, 0.0F));

		PartDefinition hand_r_finger_4_4 = hand_r_finger_4.addOrReplaceChild("hand_r_finger_4_4", CubeListBuilder.create().texOffs(94, 30).addBox(-0.5F, 0.0F, -1.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 3.5F, 0.0F, 0.2182F, 0.0F, 0.0F));

		PartDefinition hand_r_finger_5 = hand_r_3.addOrReplaceChild("hand_r_finger_5", CubeListBuilder.create().texOffs(92, 106).addBox(-0.5F, 0.0F, -1.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-2.25F, 6.5F, 0.5F, 0.1309F, 0.0F, 0.0F));

		PartDefinition hand_r_finger_5_5 = hand_r_finger_5.addOrReplaceChild("hand_r_finger_5_5", CubeListBuilder.create().texOffs(92, 109).addBox(-0.5F, 0.0F, -1.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 2.5F, 0.0F));

		PartDefinition hand_l = main.addOrReplaceChild("hand_l", CubeListBuilder.create(), PartPose.offsetAndRotation(15.0F, 0.0F, 0.0F, -0.0495F, 0.0735F, -0.1585F));

		PartDefinition hand_l_1 = hand_l.addOrReplaceChild("hand_l_1", CubeListBuilder.create().texOffs(76, 106).addBox(3.0F, 7.0F, -2.0F, 3.0F, 13.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition cube_r3 = hand_l_1.addOrReplaceChild("cube_r3", CubeListBuilder.create().texOffs(14, 86).addBox(-3.0F, -2.0F, -4.0F, 6.0F, 5.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(98, 30).addBox(1.0F, -1.5F, 2.0F, 9.0F, 8.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(14, 97).addBox(1.0F, -1.5F, -6.0F, 9.0F, 8.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(94, 62).addBox(8.0F, -3.0F, -4.0F, 3.0F, 10.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(0, 49).addBox(1.0F, -5.0F, -5.0F, 7.0F, 9.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.0F, 1.0019F, 1.0872F, -0.0436F, 0.0F, 0.0F));

		PartDefinition hand_l_2 = hand_l.addOrReplaceChild("hand_l_2", CubeListBuilder.create().texOffs(26, 107).addBox(-1.5F, 0.0F, -2.0F, 3.0F, 12.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(4.5F, 22.0F, 0.0F, -1.3368F, -0.0484F, 1.7321F));

		PartDefinition hand_l_3 = hand_l_2.addOrReplaceChild("hand_l_3", CubeListBuilder.create().texOffs(0, 113).addBox(-2.5F, 0.0F, -1.0F, 5.0F, 6.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 13.0F, -1.0F));

		PartDefinition hand_l_finger_1 = hand_l_3.addOrReplaceChild("hand_l_finger_1", CubeListBuilder.create().texOffs(34, 49).addBox(-0.5F, 0.0F, -1.0F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-3.5F, 1.5F, 1.0F, 0.7854F, 0.0F, 0.0F));

		PartDefinition hand_l_finger_2 = hand_l_3.addOrReplaceChild("hand_l_finger_2", CubeListBuilder.create().texOffs(70, 112).addBox(-0.5F, 0.0F, -1.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-2.25F, 6.5F, 0.5F, 1.1345F, 0.0F, 0.0F));

		PartDefinition hand_l_finger_2_2 = hand_l_finger_2.addOrReplaceChild("hand_l_finger_2_2", CubeListBuilder.create().texOffs(56, 94).addBox(-0.5F, 0.0F, -1.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 2.3232F, -0.3062F, 1.7017F, 0.0F, 0.0F));

		PartDefinition hand_l_finger_3 = hand_l_3.addOrReplaceChild("hand_l_finger_3", CubeListBuilder.create().texOffs(88, 16).addBox(-0.5F, 0.0F, -1.0F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-0.75F, 6.5F, 0.0F, 1.0908F, 0.0F, 0.0F));

		PartDefinition hand_l_finger_3_3 = hand_l_finger_3.addOrReplaceChild("hand_l_finger_3_3", CubeListBuilder.create().texOffs(56, 98).addBox(-0.5F, 0.0F, -1.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 3.8309F, 0.2031F, 2.1817F, 0.0F, 0.0F));

		PartDefinition hand_l_finger_4 = hand_l_3.addOrReplaceChild("hand_l_finger_4", CubeListBuilder.create().texOffs(56, 102).addBox(-0.5F, 0.0F, -1.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.75F, 6.5F, 0.0F, 1.2217F, 0.0F, 0.0F));

		PartDefinition hand_l_finger_4_4 = hand_l_finger_4.addOrReplaceChild("hand_l_finger_4_4", CubeListBuilder.create().texOffs(56, 106).addBox(-0.5F, 0.0F, -1.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 3.2835F, -0.125F, 2.0071F, 0.0F, 0.0F));

		PartDefinition hand_l_finger_5 = hand_l_3.addOrReplaceChild("hand_l_finger_5", CubeListBuilder.create().texOffs(88, 112).addBox(-0.5F, 0.0F, -1.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.25F, 6.5F, 0.5F, 1.4835F, 0.0F, 0.0F));

		PartDefinition hand_l_finger_5_5 = hand_l_finger_5.addOrReplaceChild("hand_l_finger_5_5", CubeListBuilder.create().texOffs(92, 112).addBox(-0.5F, 0.0F, -1.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 2.5F, 0.0F, 1.9199F, 0.0F, 0.0F));

		PartDefinition staff = hand_l_3.addOrReplaceChild("staff", CubeListBuilder.create().texOffs(0, 0).addBox(-76.5F, -1.0F, -1.0F, 75.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(96, 58).addBox(-88.5F, -1.0F, -9.0F, 10.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(70, 21).addBox(-78.5F, -2.0F, -5.0F, 2.0F, 4.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(38, 72).addBox(-76.5F, -1.5F, -4.0F, 2.0F, 3.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(72, 48).addBox(-65.5F, -2.0F, -5.0F, 2.0F, 4.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(114, 17).addBox(-1.5F, -2.0F, -2.0F, 2.0F, 4.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(14, 72).addBox(-90.5F, -2.0F, -5.0F, 2.0F, 4.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(114, 25).addBox(-89.5F, -1.0F, 5.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(114, 78).addBox(-89.5F, -1.0F, -6.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(114, 81).addBox(-78.5F, -1.0F, 5.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(114, 84).addBox(-78.5F, -1.0F, -6.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(78, 4).addBox(-92.5F, -1.0F, -5.0F, 2.0F, 2.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(54, 112).addBox(-97.5F, -2.0F, -2.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(112, 62).addBox(-85.5F, -2.0F, 10.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(112, 70).addBox(-85.5F, -2.0F, -14.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(38, 23).addBox(-87.5F, -4.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(98, 40).addBox(-88.5F, -2.0F, 5.0F, 10.0F, 4.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(70, 35).addBox(-88.5F, -1.0F, 7.0F, 10.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(102, 4).addBox(-88.5F, -2.0F, -7.0F, 10.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(42.5F, 6.0F, 2.0F, -0.3054F, 0.0F, 0.0F));

		PartDefinition torso = main.addOrReplaceChild("torso", CubeListBuilder.create(), PartPose.offset(7.625F, 7.7786F, -1.7572F));

		PartDefinition body_1 = torso.addOrReplaceChild("body_1", CubeListBuilder.create(), PartPose.offset(-0.125F, 0.7199F, -0.3082F));

		PartDefinition cube_r4 = body_1.addOrReplaceChild("cube_r4", CubeListBuilder.create().texOffs(0, 4).addBox(-7.5F, -5.5F, -4.0F, 16.0F, 11.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-0.5F, -5.0F, 0.0F, -0.0436F, 0.0F, 0.0F));

		PartDefinition body_2 = torso.addOrReplaceChild("body_2", CubeListBuilder.create(), PartPose.offset(-0.125F, 9.7645F, -0.22F));

		PartDefinition cube_r5 = body_2.addOrReplaceChild("cube_r5", CubeListBuilder.create().texOffs(30, 56).addBox(-4.5F, -5.0F, -3.5F, 9.0F, 11.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -5.5431F, 0.9772F, 0.0436F, 0.0F, 0.0F));

		PartDefinition body_3 = torso.addOrReplaceChild("body_3", CubeListBuilder.create(), PartPose.offset(-0.125F, 12.7459F, 0.4871F));

		PartDefinition cube_r6 = body_3.addOrReplaceChild("cube_r6", CubeListBuilder.create().texOffs(0, 23).addBox(-5.5F, -2.0F, -4.25F, 11.0F, 7.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -1.5198F, 0.0521F, 0.1309F, 0.0F, 0.0F));

		PartDefinition head_with_neck = torso.addOrReplaceChild("head_with_neck", CubeListBuilder.create(), PartPose.offset(0.375F, -9.981F, 0.0521F));

		PartDefinition cube_r7 = head_with_neck.addOrReplaceChild("cube_r7", CubeListBuilder.create().texOffs(14, 66).addBox(-2.0F, -1.0F, -1.5F, 4.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -1.7498F, 0.0109F, -0.0436F, 0.0F, 0.0F));

		PartDefinition head_without_neck = head_with_neck.addOrReplaceChild("head_without_neck", CubeListBuilder.create(), PartPose.offset(0.0F, -2.7498F, 0.0109F));

		PartDefinition cube_r8 = head_without_neck.addOrReplaceChild("cube_r8", CubeListBuilder.create().texOffs(96, 78).addBox(-4.0F, -7.0F, 4.5F, 8.0F, 14.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(68, 39).addBox(-3.5F, -9.0F, -4.5F, 7.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(0, 38).addBox(-4.5F, -8.0F, -5.5F, 9.0F, 1.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(38, 110).addBox(4.0F, 3.0F, -2.5F, 1.0F, 2.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(108, 103).addBox(-5.0F, 3.0F, -2.5F, 1.0F, 2.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(94, 16).addBox(-5.0F, -2.0F, -4.5F, 1.0F, 5.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(76, 92).addBox(4.0F, -2.0F, -4.5F, 1.0F, 5.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(72, 77).addBox(-5.0F, -7.0F, -5.5F, 1.0F, 5.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(62, 83).addBox(-4.0F, -7.0F, -6.0F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(88, 106).addBox(-3.0F, -7.0F, -6.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(48, 21).addBox(-2.0F, -7.0F, -6.0F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(68, 53).addBox(2.0F, -7.0F, -6.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(68, 48).addBox(3.0F, -7.0F, -6.0F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(72, 62).addBox(4.0F, -7.0F, -5.5F, 1.0F, 5.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(38, 39).addBox(-4.0F, -7.0F, -3.5F, 8.0F, 10.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -3.0F, 0.0F, 0.0873F, 0.0F, 0.0F));

		PartDefinition nose = head_without_neck.addOrReplaceChild("nose", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.8805F, -3.1186F, 0.0873F, 0.0F, 0.0F));

		PartDefinition cube_r9 = nose.addOrReplaceChild("cube_r9", CubeListBuilder.create().texOffs(78, 16).addBox(-0.5F, -2.2207F, 0.4575F, 1.0F, 1.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 3.1492F, -7.9012F, 0.8727F, 0.0F, 0.0F));

		PartDefinition cube_r10 = nose.addOrReplaceChild("cube_r10", CubeListBuilder.create().texOffs(102, 10).addBox(-1.0F, -3.2981F, -0.0716F, 2.0F, 2.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.75F, -5.2776F, 0.6109F, 0.0F, 0.0F));

		PartDefinition cube_r11 = nose.addOrReplaceChild("cube_r11", CubeListBuilder.create().texOffs(114, 10).addBox(-1.5F, -4.2189F, -0.7321F, 3.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -0.8992F, -1.9041F, 0.3491F, 0.0F, 0.0F));

		PartDefinition leg_l = main.addOrReplaceChild("leg_l", CubeListBuilder.create(), PartPose.offset(12.5F, 23.1519F, -1.3092F));

		PartDefinition leg_l_1 = leg_l.addOrReplaceChild("leg_l_1", CubeListBuilder.create(), PartPose.offset(0.0F, 23.6834F, 2.8349F));

		PartDefinition cube_r12 = leg_l_1.addOrReplaceChild("cube_r12", CubeListBuilder.create().texOffs(58, 56).addBox(-1.5F, -22.0986F, -2.9551F, 3.0F, 23.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.75F, 1.0F, 0.1309F, 0.0F, 0.0F));

		PartDefinition leg_l_2 = leg_l.addOrReplaceChild("leg_l_2", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 20.9334F, 3.8349F, 0.1309F, 0.0F, 0.0F));

		PartDefinition cube_r13 = leg_l_2.addOrReplaceChild("cube_r13", CubeListBuilder.create().texOffs(62, 92).addBox(-1.5F, 2.4846F, -3.8206F, 3.0F, 16.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.3927F, 0.0F, 0.0F));

		PartDefinition leg_r = main.addOrReplaceChild("leg_r", CubeListBuilder.create(), PartPose.offsetAndRotation(2.5F, 23.1519F, -1.3092F, -0.1745F, 0.0F, 0.0F));

		PartDefinition leg_r_1 = leg_r.addOrReplaceChild("leg_r_1", CubeListBuilder.create(), PartPose.offset(0.0F, 23.6834F, 2.8349F));

		PartDefinition cube_r14 = leg_r_1.addOrReplaceChild("cube_r14", CubeListBuilder.create().texOffs(0, 66).addBox(-1.5F, -22.0986F, -2.9551F, 3.0F, 23.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.75F, 1.0F, 0.1309F, 0.0F, 0.0F));

		PartDefinition leg_r_2 = leg_r.addOrReplaceChild("leg_r_2", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 20.9334F, 3.8349F, 0.2618F, 0.0F, 0.0F));

		PartDefinition cube_r15 = leg_r_2.addOrReplaceChild("cube_r15", CubeListBuilder.create().texOffs(0, 93).addBox(-1.5F, 2.4846F, -3.8206F, 3.0F, 16.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.3927F, 0.0F, 0.0F));

		return LayerDefinition.create(meshdefinition, 256, 256);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {

	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		main.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}
}